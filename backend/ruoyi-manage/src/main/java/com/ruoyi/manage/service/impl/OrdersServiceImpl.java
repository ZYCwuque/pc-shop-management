package com.ruoyi.manage.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.manage.domain.OrderItem;
import com.ruoyi.manage.domain.Orders;
import com.ruoyi.manage.mapper.OrderItemMapper;
import com.ruoyi.manage.mapper.OrdersMapper;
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
    public int updateOrders(Orders orders)
    {
        return ordersMapper.updateOrders(orders);
    }

    /**
     * 批量删除订单
     *
     * @param orderIds 需要删除的订单主键
     * @return 结果
     */
    @Override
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
        Orders order = ordersMapper.selectOrdersByOrderId(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        // 检查当前状态是否可以发货
        if (!"to_ship".equals(order.getOrderStatus())) {
            throw new RuntimeException("只有待发货状态的订单可以发货");
        }

        order.setOrderStatus("shipped");
        return ordersMapper.updateOrders(order);
    }
}