package com.ruoyi.manage.service;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.manage.controller.AfterSalesController;
import com.ruoyi.manage.controller.OrdersController;
import com.ruoyi.manage.domain.AfterSales;
import com.ruoyi.manage.domain.Orders;
import com.ruoyi.manage.domain.Products;
import com.ruoyi.manage.mapper.ProductsMapper;
import com.ruoyi.manage.service.impl.AfterSalesServiceImpl;
import com.ruoyi.manage.service.impl.CartItemsServiceImpl;
import com.ruoyi.manage.service.impl.OrdersServiceImpl;
import com.ruoyi.manage.service.impl.ProductsServiceImpl;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import static org.junit.jupiter.api.Assertions.*;

/** 只加载事务代理、实际 Mapper 和独立内存库，不启动应用或读取其数据源配置。 */
class OrderFlowTest {
    @Configuration
    @EnableTransactionManagement
    @MapperScan("com.ruoyi.manage.mapper")
    @Import({OrdersServiceImpl.class, AfterSalesServiceImpl.class, CartItemsServiceImpl.class, ProductsServiceImpl.class,
            OrdersController.class, AfterSalesController.class})
    static class TestConfig {
        @Bean(destroyMethod = "shutdown")
        EmbeddedDatabase dataSource() {
            return new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2)
                    .addScript("order-flow-schema.sql").build();
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
            SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
            factory.setDataSource(dataSource);
            factory.setTypeAliasesPackage("com.ruoyi.manage.domain");
            factory.setMapperLocations(
                    new ClassPathResource("mapper/manage/OrdersMapper.xml"),
                    new ClassPathResource("mapper/manage/AfterSalesMapper.xml"),
                    new ClassPathResource("mapper/manage/OrderItemMapper.xml"),
                    new ClassPathResource("mapper/manage/ProductsMapper.xml"),
                    new ClassPathResource("mapper/manage/CartItemsMapper.xml"));
            return factory.getObject();
        }
    }

    private static AnnotationConfigApplicationContext context;
    private static JdbcTemplate db;
    private static IOrdersService orders;
    private static IAfterSalesService sales;
    private static ICartItemsService carts;

    @BeforeAll
    static void start() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        db = new JdbcTemplate(context.getBean(DataSource.class));
        orders = context.getBean(IOrdersService.class);
        sales = context.getBean(IAfterSalesService.class);
        carts = context.getBean(ICartItemsService.class);
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    @BeforeEach
    void reset() {
        db.update("delete from tb_after_sales");
        db.update("delete from tb_order_items");
        db.update("delete from tb_orders");
        db.update("delete from tb_cart_items");
        db.update("delete from tb_products");
        db.update("insert into tb_products(product_id,product_name,price,stock_quantity,status) values(1,'PC',10,3,1)");
        db.update("insert into tb_cart_items(cart_id,user_id,product_id,quantity) values (1,7,1,2),(2,7,1,2)");
    }

    private long checkout(long cartId) {
        Map<String, Object> result = carts.checkout(7L, new Long[]{cartId}, "original");
        return (Long) result.get("orderId");
    }

    private int stock() {
        return db.queryForObject("select stock_quantity from tb_products where product_id=1", Integer.class);
    }

    private String status(long id) {
        return orders.selectOrdersByOrderId(id).getOrderStatus();
    }

    private Orders change(long id, String status) {
        Orders order = new Orders();
        order.setOrderId(id);
        order.setOrderStatus(status);
        return order;
    }

    private AfterSales review(long id, String status) {
        AfterSales request = new AfterSales();
        request.setAfterSalesId(id);
        request.setServiceStatus(status);
        return request;
    }

    private void requestReturn(long id, long orderId) {
        db.update("insert into tb_after_sales(after_sales_id,order_id,user_id,service_type,service_status) "
                + "values(?,?,7,'return','pending')", id, orderId);
    }

    @Test
    void checkoutShipReceiveAndRejectReplays() {
        long id = checkout(1);
        assertEquals("to_ship", status(id));
        assertEquals(1, stock());
        assertEquals(1, orders.updateOrderStatusToShipped(id));
        assertThrows(ServiceException.class, () -> orders.updateOrderStatusToShipped(id));
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "shipped")));
        assertEquals(1, orders.updateOrders(change(id, "completed")));
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "completed")));
        assertEquals("completed", status(id));
        assertEquals(1, stock());
    }

    @Test
    void invalidTransitionsAndStaleFormsCannotOverwriteStatus() {
        long id = checkout(1);
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "completed")));
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "returned")));
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "unknown")));
        Orders stale = orders.selectOrdersByOrderId(id);
        stale.setReceiverInfo("stale");
        assertEquals(1, orders.updateOrders(change(id, "shipped")));
        assertThrows(ServiceException.class, () -> orders.updateOrders(stale));
        assertThrows(ServiceException.class, () -> orders.updateOrders(change(id, "cancelled")));
        assertEquals("shipped", status(id));
        assertEquals("original", orders.selectOrdersByOrderId(id).getReceiverInfo());
    }

    @Test
    void concurrentShipmentsHaveOneWinner() throws Exception {
        long id = checkout(1);
        race(() -> orders.updateOrderStatusToShipped(id), () -> orders.updateOrderStatusToShipped(id));
        assertEquals("shipped", status(id));
        assertEquals(1, stock());
    }

    @Test
    void cancellationAndShippingAreExclusive() throws Exception {
        long id = checkout(1);
        boolean cancelled = race(() -> orders.updateOrders(change(id, "cancelled")),
                () -> orders.updateOrderStatusToShipped(id));
        assertEquals(cancelled ? "cancelled" : "shipped", status(id));
        assertEquals(cancelled ? 3 : 1, stock());
    }

    @Test
    void cancellationRestoresOnlyPersistedQuantitiesOnce() {
        long id = checkout(1);
        Orders cancellation = change(id, "cancelled");
        cancellation.setReceiverInfo("stale");
        assertEquals(1, orders.updateOrders(cancellation));
        assertThrows(ServiceException.class, () -> orders.updateOrders(cancellation));
        assertThrows(ServiceException.class, () -> orders.updateOrderStatusToShipped(id));
        assertEquals("original", orders.selectOrdersByOrderId(id).getReceiverInfo());
        assertEquals(3, stock());
    }

    @Test
    void competingCheckoutsCannotOversell() throws Exception {
        race(() -> checkout(1), () -> checkout(2));
        assertEquals(1, stock());
        assertEquals(1, db.queryForObject("select count(*) from tb_orders", Integer.class));
        assertEquals(1, db.queryForObject("select count(*) from tb_cart_items", Integer.class));
    }

    @Test
    void sameCartCannotBeConsumedTwiceEvenWithEnoughStock() throws Exception {
        db.update("update tb_products set stock_quantity=10");
        assertThrows(ServiceException.class, () -> carts.checkout(7L, new Long[]{1L, 1L}, "test"));
        race(() -> checkout(1), () -> checkout(1));
        assertEquals(8, stock());
        assertEquals(1, db.queryForObject("select count(*) from tb_orders", Integer.class));
    }

    @Test
    void stockFloorAndRollbackProtectMultiItemCheckout() {
        ProductsMapper products = context.getBean(ProductsMapper.class);
        assertEquals(0, products.deductStock(1L, -1L));
        assertEquals(0, products.deductStock(1L, 0L));
        assertEquals(0, products.deductStock(1L, 4L));
        assertThrows(ServiceException.class, () -> carts.checkout(7L, new Long[]{1L, 2L}, "test"));
        assertEquals(3, stock());
        assertEquals(0, db.queryForObject("select count(*) from tb_orders", Integer.class));
        assertEquals(2, db.queryForObject("select count(*) from tb_cart_items", Integer.class));
        assertEquals(1, products.deductStock(1L, 3L));
        assertEquals(0, stock());
        assertEquals(0, products.deductStock(1L, 1L));
    }

    @Test
    void competingReviewsCannotOverwriteOneAnother() throws Exception {
        long id = checkout(1);
        orders.updateOrderStatusToShipped(id);
        requestReturn(1, id);
        boolean approved = race(() -> sales.updateAfterSales(review(1, "completed")),
                () -> sales.updateAfterSales(review(1, "rejected")));
        assertEquals(approved ? "completed" : "rejected", sales.selectAfterSalesByAfterSalesId(1L).getServiceStatus());
        assertEquals(approved ? "returned" : "shipped", status(id));
        assertEquals(approved ? 3 : 1, stock());
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(1, "pending")));
    }

    @Test
    void twoApplicationsCannotRestockOneOrderTwice() throws Exception {
        long id = checkout(1);
        orders.updateOrderStatusToShipped(id);
        orders.updateOrders(change(id, "completed"));
        requestReturn(1, id);
        requestReturn(2, id);
        boolean first = race(() -> sales.updateAfterSales(review(1, "completed")),
                () -> sales.updateAfterSales(review(2, "completed")));
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(first ? 1 : 2, "completed")));
        assertEquals("pending", sales.selectAfterSalesByAfterSalesId(first ? 2L : 1L).getServiceStatus());
        assertEquals("returned", status(id));
        assertEquals(3, stock());
    }

    @Test
    void failedRestockRollsBackReviewOrderAndEarlierStockWrites() {
        long id = checkout(1);
        orders.updateOrderStatusToShipped(id);
        requestReturn(1, id);
        db.update("insert into tb_order_items(order_id,product_id,quantity) values(?,99,1)", id);
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(1, "completed")));
        assertEquals("pending", sales.selectAfterSalesByAfterSalesId(1L).getServiceStatus());
        assertEquals("shipped", status(id));
        assertEquals(1, stock());
    }

    @Test
    void reviewUsesPersistedOrderAndType() {
        long id = checkout(1);
        requestReturn(1, id);
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(1, "completed")));
        orders.updateOrderStatusToShipped(id);
        AfterSales forged = review(1, "completed");
        forged.setOrderId(id + 1);
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(forged));
        assertEquals(1, sales.updateAfterSales(review(1, "completed")));
        assertEquals("returned", status(id));
        assertEquals(3, stock());
    }

    @Test
    void productMaintenancePreservesCheckoutStockAndRejectsNegativeValues() {
        IProductsService products = context.getBean(IProductsService.class);
        db.update("update tb_products set category='old'");
        checkout(1);
        assertEquals(1, products.updateProductsCategory("old", "new"));
        assertEquals(1, products.clearProductsCategory("new"));
        assertEquals(1, products.updateProductStatus(1L, 0L));
        assertEquals(0, context.getBean(ProductsMapper.class).deductStock(1L, 1L));
        Products product = products.selectProductsByProductId(1L);
        assertNull(product.getCategory());
        product.setStockQuantity(-1L);
        assertThrows(ServiceException.class, () -> products.updateProducts(product));
        assertEquals(1, stock());
    }

    @Test
    void pendingAssignmentAndRepairDoNotReturnOrderOrStock() {
        long id = checkout(1);
        orders.updateOrderStatusToShipped(id);
        AfterSales repair = new AfterSales();
        repair.setServiceType("repair");
        repair.setOrderId(id);
        repair.setUserId(7L);
        repair.setProblemDescription("test");
        assertEquals(1, sales.insertAfterSales(repair));
        repair.setEngineerId(8L);
        assertEquals(1, sales.updateAfterSales(repair));
        long key = repair.getAfterSalesId();
        assertEquals(8L, sales.selectAfterSalesByAfterSalesId(key).getEngineerId());
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(key, "invalid")));
        assertEquals(1, sales.updateAfterSales(review(key, "completed")));
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(key, "cancelled")));
        assertEquals("shipped", status(id));
        assertEquals(1, stock());
    }

    @Test
    void cancellationCannotUseWrongOwnerOrCommitPartialRestock() {
        long id = checkout(1);
        Orders cancel = change(id, "cancelled");
        cancel.setUserId(8L);
        assertThrows(ServiceException.class, () -> orders.updateOrders(cancel));
        cancel.setUserId(7L);
        db.update("insert into tb_order_items(order_id,product_id,quantity) values(?,99,1)", id);
        assertThrows(ServiceException.class, () -> orders.updateOrders(cancel));
        assertEquals("to_ship", status(id));
        assertEquals(1, stock());
    }

    @Test
    void invalidItemCannotTriggerWholeOrderRestock() {
        long id = checkout(1);
        orders.updateOrderStatusToShipped(id);
        requestReturn(1, id);
        db.update("update tb_after_sales set item_id=-1 where after_sales_id=1");
        assertThrows(ServiceException.class, () -> sales.updateAfterSales(review(1, "completed")));
        assertEquals("pending", sales.selectAfterSalesByAfterSalesId(1L).getServiceStatus());
        assertEquals("shipped", status(id));
        assertEquals(1, stock());
    }

    @Test
    void buyerCanConfirmReceiptButOnlyStaffCanApproveReturn() {
        long id = checkout(1);
        OrdersController orderApi = context.getBean(OrdersController.class);
        AfterSalesController salesApi = context.getBean(AfterSalesController.class);
        try {
            login(7L, "buyer");
            assertTrue(orderApi.edit(change(id, "shipped")).isError());
            login(1L, "admin");
            assertTrue(orderApi.shipOrder(id).isSuccess());
            assertTrue(orderApi.shipOrder(id).isError());
            login(8L, "buyer");
            assertTrue(orderApi.edit(change(id, "completed")).isError());
            login(7L, "buyer");
            assertTrue(orderApi.edit(change(id, "completed")).isSuccess());
            requestReturn(1, id);
            assertTrue(salesApi.edit(review(1, "completed")).isError());
            login(1L, "admin");
            assertTrue(salesApi.edit(review(1, "completed")).isSuccess());
            assertEquals("returned", status(id));
            assertEquals(3, stock());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void login(long id, String roleKey) {
        SysRole role = new SysRole();
        role.setRoleKey(roleKey);
        SysUser user = new SysUser();
        user.setRoles(Collections.singletonList(role));
        LoginUser login = new LoginUser(id, null, user, Collections.emptySet());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(login, null));
    }

    // 每个任务使用独立连接。只将明确的业务拒绝计为失败，SQL 异常及超时必须使测试失败。
    private boolean race(Runnable first, Runnable second) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a = workers.submit(contender(start, first));
            Future<Boolean> b = workers.submit(contender(start, second));
            boolean firstWon = a.get(10, TimeUnit.SECONDS);
            assertNotEquals(firstWon, b.get(10, TimeUnit.SECONDS));
            return firstWon;
        } finally {
            workers.shutdownNow();
        }
    }

    private Callable<Boolean> contender(CyclicBarrier start, Runnable action) {
        return () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                action.run();
                return true;
            } catch (ServiceException rejected) {
                return false;
            }
        };
    }
}
