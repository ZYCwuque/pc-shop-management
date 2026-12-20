package com.ruoyi.manage.mapper;

import java.util.List;
import com.ruoyi.manage.domain.OrderItem;

/**
 * 订单项Mapper接口
 */
public interface OrderItemMapper
{
    /**
     * 查询订单项
     */
    public OrderItem selectOrderItemByItemId(Long itemId);

    /**
     * 查询订单项列表
     */
    public List<OrderItem> selectOrderItemList(OrderItem orderItem);

    /**
     * 根据订单ID查询订单项列表
     */
    public List<OrderItem> selectOrderItemsByOrderId(Long orderId);

    /**
     * 新增订单项
     */
    public int insertOrderItem(OrderItem orderItem);

    /**
     * 批量新增订单项
     */
    public int batchInsertOrderItem(List<OrderItem> orderItems);

    /**
     * 修改订单项
     */
    public int updateOrderItem(OrderItem orderItem);

    /**
     * 删除订单项
     */
    public int deleteOrderItemByItemId(Long itemId);

    /**
     * 批量删除订单项
     */
    public int deleteOrderItemByItemIds(Long[] itemIds);

    /**
     * 根据订单ID删除订单项
     */
    public int deleteOrderItemByOrderId(Long orderId);
}