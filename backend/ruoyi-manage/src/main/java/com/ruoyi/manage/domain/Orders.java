package com.ruoyi.manage.domain;

import java.math.BigDecimal;
import java.util.List;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 订单对象 tb_orders
 *
 * @author ruoyi
 * @date 2025-10-20
 */
public class Orders extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 订单ID */
    private Long orderId;

    /** 订单编号 */
    @Excel(name = "订单编号")
    private String orderNumber;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long userId;

    /** 订单总金额 */
    @Excel(name = "订单金额")
    private BigDecimal totalAmount;

    /** 订单状态 */
    @Excel(name = "订单状态")
    private String orderStatus;

    /** 收货信息（JSON格式） */
    @Excel(name = "收货信息", readConverterExp = "J=SON格式")
    private String receiverInfo;

    /** 订单项列表 */
    private List<OrderItem> orderItems;

    /** 用户名（非数据库字段） */
    private String userName;

    /** 商品名称显示（第一个商品名称，如果有多个则加"等"字，非数据库字段） */
    private String productNameDisplay;

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderNumber(String orderNumber)
    {
        this.orderNumber = orderNumber;
    }

    public String getOrderNumber()
    {
        return orderNumber;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setTotalAmount(BigDecimal totalAmount)
    {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getTotalAmount()
    {
        return totalAmount;
    }

    public void setOrderStatus(String orderStatus)
    {
        this.orderStatus = orderStatus;
    }

    public String getOrderStatus()
    {
        return orderStatus;
    }

    public void setReceiverInfo(String receiverInfo)
    {
        this.receiverInfo = receiverInfo;
    }

    public String getReceiverInfo()
    {
        return receiverInfo;
    }

    public List<OrderItem> getOrderItems() {
        return orderItems;
    }

    public void setOrderItems(List<OrderItem> orderItems) {
        this.orderItems = orderItems;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getProductNameDisplay() {
        return productNameDisplay;
    }

    public void setProductNameDisplay(String productNameDisplay) {
        this.productNameDisplay = productNameDisplay;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
                .append("orderId", getOrderId())
                .append("orderNumber", getOrderNumber())
                .append("userId", getUserId())
                .append("userName", getUserName())
                .append("totalAmount", getTotalAmount())
                .append("orderStatus", getOrderStatus())
                .append("receiverInfo", getReceiverInfo())
                .append("remark", getRemark())
                .append("createTime", getCreateTime())
                .toString();
    }
}