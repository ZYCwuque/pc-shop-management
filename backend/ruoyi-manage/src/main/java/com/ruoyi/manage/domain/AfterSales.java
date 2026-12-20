package com.ruoyi.manage.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 售后对象 tb_after_sales
 * 
 * @author ruoyi
 * @date 2025-10-20
 */
public class AfterSales extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 售后ID */
    private Long afterSalesId;

    /** 订单ID */
    @Excel(name = "订单ID")
    private Long orderId;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long userId;

    /** 售后工程师ID */
    @Excel(name = "售后工程师ID")
    private Long engineerId;

    /** 服务类型 */
    @Excel(name = "服务类型")
    private String serviceType;

    /** 问题描述 */
    @Excel(name = "问题描述")
    private String problemDescription;

    /** 售后状态 */
    @Excel(name = "售后状态")
    private String serviceStatus;

    /** 预约服务日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "预约服务日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date scheduledDate;

    /** 预约时间段 */
    @Excel(name = "预约时间段")
    private String scheduledTime;

    /** 订单编号（非数据库字段，关联查询） */
    private String orderNumber;

    /** 用户名（非数据库字段，关联查询） */
    private String userName;

    /** 订单项ID */
    @Excel(name = "订单项ID")
    private Long itemId;

    /** 商品名称（非数据库字段，关联查询） */
    private String productName;

    /** 工程师名称（非数据库字段，关联查询） */
    private String engineerName;

    public void setAfterSalesId(Long afterSalesId) 
    {
        this.afterSalesId = afterSalesId;
    }

    public Long getAfterSalesId() 
    {
        return afterSalesId;
    }

    public void setOrderId(Long orderId) 
    {
        this.orderId = orderId;
    }

    public Long getOrderId() 
    {
        return orderId;
    }

    public void setUserId(Long userId) 
    {
        this.userId = userId;
    }

    public Long getUserId() 
    {
        return userId;
    }

    public void setEngineerId(Long engineerId) 
    {
        this.engineerId = engineerId;
    }

    public Long getEngineerId() 
    {
        return engineerId;
    }

    public void setServiceType(String serviceType) 
    {
        this.serviceType = serviceType;
    }

    public String getServiceType() 
    {
        return serviceType;
    }

    public void setProblemDescription(String problemDescription) 
    {
        this.problemDescription = problemDescription;
    }

    public String getProblemDescription() 
    {
        return problemDescription;
    }

    public void setServiceStatus(String serviceStatus) 
    {
        this.serviceStatus = serviceStatus;
    }

    public String getServiceStatus() 
    {
        return serviceStatus;
    }

    public void setScheduledDate(Date scheduledDate) 
    {
        this.scheduledDate = scheduledDate;
    }

    public Date getScheduledDate() 
    {
        return scheduledDate;
    }

    public void setScheduledTime(String scheduledTime) 
    {
        this.scheduledTime = scheduledTime;
    }

    public String getScheduledTime() 
    {
        return scheduledTime;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getEngineerName() {
        return engineerName;
    }

    public void setEngineerName(String engineerName) {
        this.engineerName = engineerName;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("afterSalesId", getAfterSalesId())
            .append("orderId", getOrderId())
            .append("userId", getUserId())
            .append("engineerId", getEngineerId())
            .append("serviceType", getServiceType())
            .append("problemDescription", getProblemDescription())
            .append("serviceStatus", getServiceStatus())
            .append("scheduledDate", getScheduledDate())
            .append("scheduledTime", getScheduledTime())
            .append("createTime", getCreateTime())
            .toString();
    }
}
