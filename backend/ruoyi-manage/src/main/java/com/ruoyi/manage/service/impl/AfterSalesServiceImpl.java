package com.ruoyi.manage.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.manage.mapper.AfterSalesMapper;
import com.ruoyi.manage.domain.AfterSales;
import com.ruoyi.manage.service.IAfterSalesService;
import com.ruoyi.manage.service.IOrdersService;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.transaction.annotation.Transactional;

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
        String status = afterSales.getServiceStatus();
        if (status != null && !status.isEmpty() && !"pending".equals(status)) {
            throw new ServiceException("新售后申请必须为待处理状态");
        }
        afterSales.setServiceStatus("pending");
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
    @Transactional
    public int updateAfterSales(AfterSales afterSales)
    {
        String target = afterSales.getServiceStatus();
        if (target == null || target.isEmpty()) {
            afterSales.setServiceStatus("pending");
        } else if (!"pending".equals(target) && !"completed".equals(target)
                && !"rejected".equals(target) && !"cancelled".equals(target)) {
            throw new ServiceException("不允许的售后状态变更");
        }
        if (afterSalesMapper.updateAfterSales(afterSales) != 1) {
            throw new ServiceException("售后申请已处理或信息不匹配");
        }
        if ("completed".equals(target)) {
            // 条件更新成功后，持有该行写锁。使用数据库中的关联信息，不能依赖请求体。
            AfterSales saved = afterSalesMapper.selectAfterSalesByAfterSalesId(afterSales.getAfterSalesId());
            if ("return".equals(saved.getServiceType())) {
                ordersService.completeReturn(saved.getOrderId(), saved.getItemId());
            }
        }
        return 1;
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
