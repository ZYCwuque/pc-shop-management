package com.ruoyi.manage.service.impl;

import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.manage.domain.OrderItem;
import com.ruoyi.manage.domain.Orders;
import com.ruoyi.manage.mapper.OrderItemMapper;
import com.ruoyi.manage.mapper.OrdersMapper;
import com.ruoyi.manage.mapper.ProductsMapper;
import com.ruoyi.manage.service.IOrdersService;

/**
 * 订单Service业务层处理
 *
 * @author ruoyi
 * @date 2025-10-20
 */
@Service
public class OrdersServiceImpl implements IOrdersService
{
    @Autowired
    private OrdersMapper ordersMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ProductsMapper productsMapper;

    /**
     * 查询订单
     *
     * @param orderId 订单主键
     * @return 订单
     */
    @Override
    public Orders selectOrdersByOrderId(Long orderId)
    {
        return ordersMapper.selectOrdersByOrderId(orderId);
    }

    /**
     * 查询订单详情（包含订单项）
     */
    @Override
    public Orders selectOrderWithItemsByOrderId(Long orderId) {
        Orders order = ordersMapper.selectOrdersByOrderId(orderId);
        if (order != null) {
            List<OrderItem> orderItems = orderItemMapper.selectOrderItemsByOrderId(orderId);
            order.setOrderItems(orderItems);
        }
        return order;
    }

    /**
     * 查询订单列表
     *
     * @param orders 订单
     * @return 订单
     */
    @Override
    public List<Orders> selectOrdersList(Orders orders)
    {
        List<Orders> list = ordersMapper.selectOrdersList(orders);
        // 为每个订单设置商品名称显示
        for (Orders order : list) {
            setProductNameDisplay(order);
        }
        return list;
    }

    /**
     * 设置订单的商品名称显示（第一个商品名称，如果有多个则加"等"字）
     */
    private void setProductNameDisplay(Orders order) {
        List<OrderItem> orderItems = orderItemMapper.selectOrderItemsByOrderId(order.getOrderId());
        if (orderItems != null && !orderItems.isEmpty()) {
            String firstProductName = orderItems.get(0).getProductName();
            if (orderItems.size() > 1) {
                order.setProductNameDisplay(firstProductName + "等");
            } else {
                order.setProductNameDisplay(firstProductName);
            }
        } else {
            order.setProductNameDisplay("-");
        }
    }

    /**
     * 新增订单
     *
     * @param orders 订单
     * @return 结果
     */
    @Override
    public int insertOrders(Orders orders)
    {
        if (orders.getOrderStatus() != null && !orders.getOrderStatus().isEmpty()
                && !"to_ship".equals(orders.getOrderStatus())) {
            throw new ServiceException("新订单必须为待发货状态");
        }
        orders.setOrderStatus("to_ship");
        orders.setCreateTime(DateUtils.getNowDate());
        return ordersMapper.insertOrders(orders);
    }

    /**
     * 修改订单
     *
     * @param orders 订单
     * @return 结果
     */
    @Override
    @Transactional
    public int updateOrders(Orders orders)
    {
        Long orderId = orders.getOrderId();
        String status = orders.getOrderStatus();
        // 状态操作只写状态，避免旧表单覆盖收货地址、金额等字段。
        if ("shipped".equals(status)) {
            return updateOrderStatusToShipped(orderId);
        }
        if ("completed".equals(status)) {
            return requireOne(ordersMapper.confirmReceipt(orders), "只有已发货订单可以确认收货");
        }
        if ("cancelled".equals(status)) {
            requireOne(ordersMapper.cancelOrder(orders), "只有待发货订单可以取消");
            restoreStock(orderId, null);
            return 1;
        }
        if (status != null && !status.isEmpty() && !"to_ship".equals(status)) {
            throw new ServiceException("不允许的订单状态变更");
        }
        if ((orders.getOrderNumber() == null || orders.getOrderNumber().isEmpty()) && orders.getUserId() == null
                && orders.getTotalAmount() == null && orders.getCreateTime() == null
                && (orders.getReceiverInfo() == null || orders.getReceiverInfo().isEmpty())) {
            throw new ServiceException("缺少可修改的订单信息");
        }
        return requireOne(ordersMapper.updateOrders(orders), "订单不存在或状态已变更");
    }

    /**
     * 批量删除订单
     *
     * @param orderIds 需要删除的订单主键
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteOrdersByOrderIds(Long[] orderIds)
    {
        // 先删除订单项
        for (Long orderId : orderIds) {
            orderItemMapper.deleteOrderItemByOrderId(orderId);
        }
        // 再删除订单
        return ordersMapper.deleteOrdersByOrderIds(orderIds);
    }

    /**
     * 删除订单信息
     *
     * @param orderId 订单主键
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteOrdersByOrderId(Long orderId)
    {
        // 先删除订单项
        orderItemMapper.deleteOrderItemByOrderId(orderId);
        // 再删除订单
        return ordersMapper.deleteOrdersByOrderId(orderId);
    }

    /**
     * 更新订单状态为已发货
     */
    @Override
    public int updateOrderStatusToShipped(Long orderId) {
        if (ordersMapper.shipOrder(orderId) != 1) {
            // 仅在失败时查询，以保留原有错误提示。
            if (ordersMapper.selectOrdersByOrderId(orderId) == null) {
                throw new ServiceException("订单不存在");
            }
            throw new ServiceException("只有待发货状态的订单可以发货");
        }
        return 1;
    }

    @Override
    @Transactional
    public void completeReturn(Long orderId, Long itemId) {
        requireOne(ordersMapper.returnOrder(orderId), "订单不可退货或已退货");
        restoreStock(orderId, itemId);
    }

    private void restoreStock(Long orderId, Long itemId) {
        List<OrderItem> items = orderItemMapper.selectOrderItemsByOrderId(orderId);
        if (itemId != null) {
            items.removeIf(item -> !itemId.equals(item.getItemId()));
            if (items.isEmpty()) {
                throw new ServiceException("退货商品不属于该订单");
            }
        }
        items.sort(Comparator.comparing(OrderItem::getProductId));
        for (OrderItem item : items) {
            requireOne(productsMapper.restoreStock(item.getProductId(), item.getQuantity()), "商品库存回补失败");
        }
    }

    private int requireOne(int count, String message) {
        if (count != 1) {
            throw new ServiceException(message);
        }
        return count;
    }
}
