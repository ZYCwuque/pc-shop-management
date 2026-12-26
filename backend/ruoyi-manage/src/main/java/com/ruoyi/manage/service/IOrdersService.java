package com.ruoyi.manage.service;

import java.util.List;
import com.ruoyi.manage.domain.Orders;

/**
 * 订单Service接口
 *
 * @author ruoyi
 * @date 2025-10-20
 */
public interface IOrdersService
{
    /**
     * 查询订单
     *
     * @param orderId 订单主键
     * @return 订单
     */
    public Orders selectOrdersByOrderId(Long orderId);

    /**
     * 查询订单列表
     *
     * @param orders 订单
     * @return 订单集合
     */
    public List<Orders> selectOrdersList(Orders orders);

    /**
     * 新增订单
     *
     * @param orders 订单
     * @return 结果
     */
    public int insertOrders(Orders orders);

    /**
     * 修改订单
     *
     * @param orders 订单
     * @return 结果
     */
    public int updateOrders(Orders orders);

    /**
     * 批量删除订单
     *
     * @param orderIds 需要删除的订单主键集合
     * @return 结果
     */
    public int deleteOrdersByOrderIds(Long[] orderIds);

    /**
     * 删除订单信息
     *
     * @param orderId 订单主键
     * @return 结果
     */
    public int deleteOrdersByOrderId(Long orderId);

    /**
     * 查询订单详情（包含订单项）
     */
    public Orders selectOrderWithItemsByOrderId(Long orderId);

    /**
     * 更新订单状态为已发货
     */
    public int updateOrderStatusToShipped(Long orderId);

    /** 仅供退货售后审核通过时调用。 */
    void completeReturn(Long orderId, Long itemId);
}