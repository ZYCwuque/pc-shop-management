package com.ruoyi.manage.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.manage.domain.CartItems;
import com.ruoyi.manage.domain.OrderItem;
import com.ruoyi.manage.domain.Orders;
import com.ruoyi.manage.domain.Products;
import com.ruoyi.manage.mapper.CartItemsMapper;
import com.ruoyi.manage.mapper.OrderItemMapper;
import com.ruoyi.manage.mapper.OrdersMapper;
import com.ruoyi.manage.mapper.ProductsMapper;
import com.ruoyi.manage.service.ICartItemsService;

/**
 * 购物车Service业务层处理
 *
 * @author ruoyi
 * @date 2025-10-20
 */
@Service
public class CartItemsServiceImpl implements ICartItemsService
{
    // 同一进程内并发结算保留原 ORD + 毫秒数字格式，跨进程仍由订单号唯一索引兜底。
    private static final AtomicLong LAST_ORDER_TIME = new AtomicLong();
    private static final Logger logger = LoggerFactory.getLogger(CartItemsServiceImpl.class);
    
    @Autowired
    private CartItemsMapper cartItemsMapper;

    @Autowired
    private ProductsMapper productsMapper;

    @Autowired
    private OrdersMapper ordersMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    /**
     * 查询购物车
     *
     * @param cartId 购物车主键
     * @return 购物车
     */
    @Override
    public CartItems selectCartItemsByCartId(Long cartId)
    {
        return cartItemsMapper.selectCartItemsByCartId(cartId);
    }

    /**
     * 查询购物车列表
     *
     * @param cartItems 购物车
     * @return 购物车
     */
    @Override
    public List<CartItems> selectCartItemsList(CartItems cartItems)
    {
        logger.info("查询购物车列表，参数：userId={}, productId={}, productName={}", 
            cartItems.getUserId(), cartItems.getProductId(), cartItems.getProductName());
        List<CartItems> list = cartItemsMapper.selectCartItemsList(cartItems);
        logger.info("查询结果：找到{}条记录", list.size());
        if (list.size() > 0) {
            logger.info("第一条记录：cartId={}, userId={}, productId={}, quantity={}", 
                list.get(0).getCartId(), list.get(0).getUserId(), 
                list.get(0).getProductId(), list.get(0).getQuantity());
        }
        return list;
    }

    /**
     * 新增购物车
     *
     * @param cartItems 购物车
     * @return 结果
     */
    @Override
    public int insertCartItems(CartItems cartItems)
    {
        cartItems.setCreateTime(DateUtils.getNowDate());
        return cartItemsMapper.insertCartItems(cartItems);
    }

    /**
     * 修改购物车
     *
     * @param cartItems 购物车
     * @return 结果
     */
    @Override
    public int updateCartItems(CartItems cartItems)
    {
        return cartItemsMapper.updateCartItems(cartItems);
    }

    /**
     * 批量删除购物车
     *
     * @param cartIds 需要删除的购物车主键
     * @return 结果
     */
    @Override
    public int deleteCartItemsByCartIds(Long[] cartIds)
    {
        return cartItemsMapper.deleteCartItemsByCartIds(cartIds);
    }

    /**
     * 删除购物车信息
     *
     * @param cartId 购物车主键
     * @return 结果
     */
    @Override
    public int deleteCartItemsByCartId(Long cartId)
    {
        return cartItemsMapper.deleteCartItemsByCartId(cartId);
    }

    /**
     * 根据用户ID查询购物车列表（包含商品信息）
     */
    @Override
    public List<CartItems> selectCartItemsWithProductsByUserId(Long userId) {
        return cartItemsMapper.selectCartItemsWithProductsByUserId(userId);
    }

    /**
     * 添加到购物车
     */
    @Override
    public int addToCart(CartItems cartItems) {
        // 检查商品是否存在且上架
        Products product = productsMapper.selectProductsByProductId(cartItems.getProductId());
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        if (product.getStatus() != 1) {
            throw new RuntimeException("商品已下架");
        }
        if (product.getStockQuantity() < cartItems.getQuantity()) {
            throw new RuntimeException("商品库存不足");
        }

        // 查询所有匹配的购物车项（处理重复数据的情况）
        List<CartItems> existingItems = cartItemsMapper.selectCartItemsListByUserIdAndProductId(
                cartItems.getUserId(), cartItems.getProductId());

        if (existingItems != null && !existingItems.isEmpty()) {
            // 如果存在多条记录，合并它们
            if (existingItems.size() > 1) {
                // 计算总数量
                long totalQuantity = existingItems.stream()
                        .mapToLong(CartItems::getQuantity)
                        .sum();
                totalQuantity += cartItems.getQuantity();
                
                // 检查库存
                if (product.getStockQuantity() < totalQuantity) {
                    throw new RuntimeException("商品库存不足");
                }
                
                // 保留第一条记录，更新数量
                CartItems firstItem = existingItems.get(0);
                firstItem.setQuantity(totalQuantity);
                cartItemsMapper.updateCartItems(firstItem);
                
                // 删除其他重复记录
                Long[] cartIdsToDelete = existingItems.stream()
                        .skip(1)
                        .map(CartItems::getCartId)
                        .toArray(Long[]::new);
                if (cartIdsToDelete.length > 0) {
                    cartItemsMapper.deleteCartItemsByCartIds(cartIdsToDelete);
                }
                
                return 1;
            } else {
                // 只有一条记录，更新数量
                CartItems existingItem = existingItems.get(0);
                long newQuantity = existingItem.getQuantity() + cartItems.getQuantity();
                if (product.getStockQuantity() < newQuantity) {
                    throw new RuntimeException("商品库存不足");
                }
                existingItem.setQuantity(newQuantity);
                return cartItemsMapper.updateCartItems(existingItem);
            }
        } else {
            // 新增
            cartItems.setCreateTime(DateUtils.getNowDate());
            int insertResult = cartItemsMapper.insertCartItems(cartItems);
            logger.info("新增购物车项：userId={}, productId={}, quantity={}, cartId={}, result={}", 
                cartItems.getUserId(), cartItems.getProductId(), cartItems.getQuantity(), 
                cartItems.getCartId(), insertResult);
            return insertResult;
        }
    }

    /**
     * 更新购物车商品数量
     */
    @Override
    public int updateCartItemQuantity(Long cartId, Long quantity) {
        CartItems cartItem = cartItemsMapper.selectCartItemsByCartId(cartId);
        if (cartItem == null) {
            throw new RuntimeException("购物车项不存在");
        }

        Products product = productsMapper.selectProductsByProductId(cartItem.getProductId());
        if (product.getStockQuantity() < quantity) {
            throw new RuntimeException("商品库存不足");
        }

        cartItem.setQuantity(quantity);
        return cartItemsMapper.updateCartItems(cartItem);
    }

    /**
     * 清空用户购物车
     */
    @Override
    public int clearUserCart(Long userId) {
        List<CartItems> cartItems = cartItemsMapper.selectCartItemsList(new CartItems());
        cartItems.removeIf(item -> !item.getUserId().equals(userId));

        Long[] cartIds = cartItems.stream()
                .map(CartItems::getCartId)
                .toArray(Long[]::new);

        return deleteCartItemsByCartIds(cartIds);
    }

    /**
     * 结算购物车生成订单
     */
    @Override
    @Transactional
    public Map<String, Object> checkout(Long userId, Long[] cartIds, String receiverInfo) {
        if (cartIds == null || cartIds.length == 0) {
            throw new RuntimeException("请选择要结算的商品");
        }

        // 锁定本次结算的购物车行。重复 ID、已结算或不属于本人的行均不能创建订单。
        List<CartItems> cartItemsToCheckout = cartItemsMapper.lockForCheckout(userId, cartIds);
        if (cartItemsToCheckout.size() != cartIds.length) {
            throw new ServiceException("购物车项无效或已结算");
        }
        cartItemsToCheckout.sort(Comparator.comparing(CartItems::getProductId));
        BigDecimal totalAmount = BigDecimal.ZERO;
        String orderNumber = "ORD" + LAST_ORDER_TIME.updateAndGet(last -> Math.max(System.currentTimeMillis(), last + 1));

        for (CartItems cartItem : cartItemsToCheckout) {
            if (cartItem.getQuantity() == null || cartItem.getQuantity() <= 0) {
                throw new ServiceException("结算数量必须大于零");
            }
            Products product = productsMapper.selectProductsByProductId(cartItem.getProductId());
            if (product == null) {
                throw new RuntimeException("商品不存在: " + cartItem.getProductId());
            }
            if (!Long.valueOf(1).equals(product.getStatus())) {
                throw new ServiceException("商品已下架: " + product.getProductName());
            }
            if (productsMapper.deductStock(product.getProductId(), cartItem.getQuantity()) != 1) {
                throw new ServiceException("商品库存不足或已下架: " + product.getProductName());
            }

            // 计算金额
            BigDecimal itemTotal = product.getPrice().multiply(new BigDecimal(cartItem.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);
            cartItem.setProduct(product);
        }

        // 创建主订单
        Orders order = new Orders();
        order.setOrderNumber(orderNumber);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        // 修改：结算后直接设置为"待发货"状态
        order.setOrderStatus("to_ship"); // 待发货
        order.setReceiverInfo(receiverInfo);
        order.setCreateTime(DateUtils.getNowDate());

        int orderResult = ordersMapper.insertOrders(order);
        if (orderResult != 1) {
            throw new RuntimeException("创建订单失败");
        }

        // 创建订单项
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItems cartItem : cartItemsToCheckout) {
            Products product = cartItem.getProduct();
            BigDecimal itemTotal = product.getPrice().multiply(new BigDecimal(cartItem.getQuantity()));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getOrderId());
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setProductName(product.getProductName());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setProductPrice(product.getPrice());
            orderItem.setItemAmount(itemTotal);
            orderItem.setCreateTime(DateUtils.getNowDate());

            orderItems.add(orderItem);
        }

        // 批量插入订单项
        if (orderItemMapper.batchInsertOrderItem(orderItems) != orderItems.size()) {
            throw new ServiceException("创建订单项失败");
        }
        if (cartItemsMapper.deleteCartItemsByCartIds(cartIds) != cartIds.length) {
            throw new ServiceException("购物车项已变更");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderNumber", orderNumber);
        result.put("totalAmount", totalAmount);
        result.put("itemCount", cartItemsToCheckout.size());
        result.put("orderId", order.getOrderId());

        return result;
    }
}