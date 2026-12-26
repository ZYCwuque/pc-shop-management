package com.ruoyi.manage.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.manage.domain.Orders;
import com.ruoyi.manage.service.IOrdersService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 订单Controller
 *
 * @author ruoyi
 * @date 2025-10-20
 */
@RestController
@RequestMapping("/manage/orders")
public class OrdersController extends BaseController
{
    @Autowired
    private IOrdersService ordersService;

    /**
     * 查询订单列表
     */

    @GetMapping("/list")
    public TableDataInfo list(Orders orders)
    {
        startPage();
        List<Orders> list = ordersService.selectOrdersList(orders);
        return getDataTable(list);
    }

    /**
     * 导出订单列表
     */

    @Log(title = "订单", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Orders orders)
    {
        List<Orders> list = ordersService.selectOrdersList(orders);
        ExcelUtil<Orders> util = new ExcelUtil<Orders>(Orders.class);
        util.exportExcel(response, list, "订单数据");
    }

    /**
     * 获取订单详细信息
     */

    @GetMapping(value = "/{orderId}")
    public AjaxResult getInfo(@PathVariable("orderId") Long orderId)
    {
        return success(ordersService.selectOrderWithItemsByOrderId(orderId));
    }

    /**
     * 新增订单
     */

    @Log(title = "订单", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Orders orders)
    {
        return toAjax(ordersService.insertOrders(orders));
    }

    /**
     * 修改订单
     */
    @PreAuthorize("@ss.hasPermi('manage:orders:edit') or @ss.hasRole('boss') or @ss.hasRole('admin') or @ss.hasRole('buyer')")
    @Log(title = "订单", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Orders orders)
    {
        // 买家只能操作自己的订单。服务层在写入时再次校验状态。
        // hasRole 对 admin 也返回 true，管理角色不能落入买家限制。
        if (getUserId() != null && SecurityUtils.hasRole("buyer")
                && !SecurityUtils.hasRole("admin") && !SecurityUtils.hasRole("boss")) {
            // 验证该订单是否属于当前用户
            Orders existingOrder = ordersService.selectOrdersByOrderId(orders.getOrderId());
            if (existingOrder == null || !existingOrder.getUserId().equals(getUserId())) {
                return error("无权修改该订单");
            }
            orders.setUserId(getUserId());
            String target = orders.getOrderStatus();
            if (!"cancelled".equals(target) && !"completed".equals(target) && !"to_ship".equals(target)) {
                return error("只能取消待发货订单或确认已发货订单收货");
            }
        }
        return toAjax(ordersService.updateOrders(orders));
    }

    /**
     * 删除订单
     */

    @Log(title = "订单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{orderIds}")
    public AjaxResult remove(@PathVariable Long[] orderIds)
    {
        return toAjax(ordersService.deleteOrdersByOrderIds(orderIds));
    }

    /**
     * 订单发货
     */

    @Log(title = "订单发货", businessType = BusinessType.UPDATE)
    @PutMapping("/{orderId}/ship")
    public AjaxResult shipOrder(@PathVariable("orderId") Long orderId)
    {
        try {
            int result = ordersService.updateOrderStatusToShipped(orderId);
            if (result > 0) {
                return AjaxResult.success("发货成功");
            } else {
                return AjaxResult.error("发货失败");
            }
        } catch (RuntimeException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("发货操作异常", e);
            return AjaxResult.error("发货操作异常: " + e.getMessage());
        }
    }

    // 文件: OrdersController.java - 添加新接口
    /**
     * 查询我的订单列表
     */

    @GetMapping("/my")
    public TableDataInfo myOrders(Orders orders)
    {
        // 获取当前登录用户ID
        Long userId = getLoginUser().getUserId();
        orders.setUserId(userId);
        startPage();
        List<Orders> list = ordersService.selectOrdersList(orders);
        return getDataTable(list);
    }
}