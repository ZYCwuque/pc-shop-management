package com.ruoyi.manage.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.manage.mapper.AfterSalesMapper;
import com.ruoyi.manage.domain.AfterSales;
import com.ruoyi.manage.service.IAfterSalesService;
import com.ruoyi.manage.service.IOrdersService;
import com.ruoyi.manage.domain.Orders;

/**
 * 售后Service业务层处理
 * 
 * @author ruoyi
 * @date 2025-10-20
 */
@Service
public class AfterSalesServiceImpl implements IAfterSalesService 
{
    @Autowired
    private AfterSalesMapper afterSalesMapper;

    @Autowired
    private IOrdersService ordersService;

    /**
     * 查询售后
     * 
     * @param afterSalesId 售后主键
     * @return 售后
     */
    @Override
    public AfterSales selectAfterSalesByAfterSalesId(Long afterSalesId)
    {
        return afterSalesMapper.selectAfterSalesByAfterSalesId(afterSalesId);
    }

    /**
     * 查询售后列表
     * 
     * @param afterSales 售后
     * @return 售后
     */
    @Override
    public List<AfterSales> selectAfterSalesList(AfterSales afterSales)
    {
        return afterSalesMapper.selectAfterSalesList(afterSales);
    }

    /**
     * 新增售后
     * 
     * @param afterSales 售后
     * @return 结果
     */
    @Override
    public int insertAfterSales(AfterSales afterSales)
    {
        afterSales.setCreateTime(DateUtils.getNowDate());
        return afterSalesMapper.insertAfterSales(afterSales);
    }

    /**
     * 修改售后
     * 
     * @param afterSales 售后
     * @return 结果
     */
    @Override
    public int updateAfterSales(AfterSales afterSales)
    {
        // 获取更新前的售后记录，用于判断状态变化
        AfterSales existingAfterSales = afterSalesMapper.selectAfterSalesByAfterSalesId(afterSales.getAfterSalesId());
        
        int result = afterSalesMapper.updateAfterSales(afterSales);
        
        // 如果退货服务完成，更新订单状态为"已退货"
        if (result > 0 && existingAfterSales != null) {
            // 检查是否为退货服务且状态变为已完成
            if ("return".equals(afterSales.getServiceType()) 
                && "completed".equals(afterSales.getServiceStatus())
                && !"completed".equals(existingAfterSales.getServiceStatus())) {
                // 更新订单状态为"已退货"
                try {
                    Orders order = ordersService.selectOrdersByOrderId(afterSales.getOrderId());
                    if (order != null && !"returned".equals(order.getOrderStatus())) {
                        order.setOrderStatus("returned");
                        ordersService.updateOrders(order);
                    }
                } catch (Exception e) {
                    // 记录日志但不影响售后更新
                    System.err.println("更新订单状态为已退货失败: " + e.getMessage());
                }
            }
        }
        
        return result;
    }

    /**
     * 批量删除售后
     * 
     * @param afterSalesIds 需要删除的售后主键
     * @return 结果
     */
    @Override
    public int deleteAfterSalesByAfterSalesIds(Long[] afterSalesIds)
    {
        return afterSalesMapper.deleteAfterSalesByAfterSalesIds(afterSalesIds);
    }

    /**
     * 删除售后信息
     * 
     * @param afterSalesId 售后主键
     * @return 结果
     */
    @Override
    public int deleteAfterSalesByAfterSalesId(Long afterSalesId)
    {
        return afterSalesMapper.deleteAfterSalesByAfterSalesId(afterSalesId);
    }
}
