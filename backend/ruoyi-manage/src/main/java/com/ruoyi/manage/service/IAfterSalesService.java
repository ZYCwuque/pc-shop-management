package com.ruoyi.manage.service;

import java.util.List;
import com.ruoyi.manage.domain.AfterSales;

/**
 * 售后Service接口
 * 
 * @author ruoyi
 * @date 2025-10-20
 */
public interface IAfterSalesService 
{
    /**
     * 查询售后
     * 
     * @param afterSalesId 售后主键
     * @return 售后
     */
    public AfterSales selectAfterSalesByAfterSalesId(Long afterSalesId);

    /**
     * 查询售后列表
     * 
     * @param afterSales 售后
     * @return 售后集合
     */
    public List<AfterSales> selectAfterSalesList(AfterSales afterSales);

    /**
     * 新增售后
     * 
     * @param afterSales 售后
     * @return 结果
     */
    public int insertAfterSales(AfterSales afterSales);

    /**
     * 修改售后
     * 
     * @param afterSales 售后
     * @return 结果
     */
    public int updateAfterSales(AfterSales afterSales);

    /**
     * 批量删除售后
     * 
     * @param afterSalesIds 需要删除的售后主键集合
     * @return 结果
     */
    public int deleteAfterSalesByAfterSalesIds(Long[] afterSalesIds);

    /**
     * 删除售后信息
     * 
     * @param afterSalesId 售后主键
     * @return 结果
     */
    public int deleteAfterSalesByAfterSalesId(Long afterSalesId);
}
