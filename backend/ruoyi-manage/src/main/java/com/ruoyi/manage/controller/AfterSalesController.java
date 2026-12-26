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
import com.ruoyi.manage.domain.AfterSales;
import com.ruoyi.manage.service.IAfterSalesService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.manage.mapper.AftersalesUserMapper;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 售后Controller
 * 
 * @author ruoyi
 * @date 2025-10-20
 */
@RestController
@RequestMapping("/manage/aftersales")
public class AfterSalesController extends BaseController {
    @Autowired
    private IAfterSalesService afterSalesService;

    @Autowired
    private AftersalesUserMapper aftersalesUserMapper;

    /**
     * 查询售后列表
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:list') or @ss.hasRole('boss') or @ss.hasRole('admin') or @ss.hasRole('buyer')")
    @GetMapping("/list")
    public TableDataInfo list(AfterSales afterSales) {
        // 如果是buyer角色，只允许查询自己的售后记录
        if (getUserId() != null && SecurityUtils.hasRole("buyer")) {
            afterSales.setUserId(getUserId());
        }
        startPage();
        List<AfterSales> list = afterSalesService.selectAfterSalesList(afterSales);
        return getDataTable(list);
    }

    /**
     * 导出售后列表
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:export') or @ss.hasRole('boss') or @ss.hasRole('admin')")
    @Log(title = "售后", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AfterSales afterSales) {
        List<AfterSales> list = afterSalesService.selectAfterSalesList(afterSales);
        ExcelUtil<AfterSales> util = new ExcelUtil<AfterSales>(AfterSales.class);
        util.exportExcel(response, list, "售后数据");
    }

    /**
     * 获取售后详细信息
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:query') or @ss.hasRole('Aftersales') or @ss.hasRole('AfterSales') or @ss.hasRole('boss') or @ss.hasRole('admin')")
    @GetMapping(value = "/{afterSalesId}")
    public AjaxResult getInfo(@PathVariable("afterSalesId") Long afterSalesId) {
        return success(afterSalesService.selectAfterSalesByAfterSalesId(afterSalesId));
    }

    /**
     * 新增售后
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:add') or @ss.hasRole('boss') or @ss.hasRole('admin') or @ss.hasRole('buyer')")
    @Log(title = "售后", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AfterSales afterSales) {
        return toAjax(afterSalesService.insertAfterSales(afterSales));
    }

    /**
     * 修改售后
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:edit') or @ss.hasRole('Aftersales') or @ss.hasRole('AfterSales') or @ss.hasRole('boss') or @ss.hasRole('admin') or @ss.hasRole('buyer')")
    @Log(title = "售后", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AfterSales afterSales) {
        // 如果是buyer角色，只允许修改自己的售后记录
        // hasRole 对 admin 也返回 true，管理角色不能落入买家限制。
        if (getUserId() != null && SecurityUtils.hasRole("buyer")
                && !SecurityUtils.hasRole("admin") && !SecurityUtils.hasRole("boss")
                && !SecurityUtils.hasRole("Aftersales") && !SecurityUtils.hasRole("AfterSales")) {
            // 验证该售后记录是否属于当前用户
            AfterSales existingAfterSales = afterSalesService.selectAfterSalesByAfterSalesId(afterSales.getAfterSalesId());
            if (existingAfterSales == null || !existingAfterSales.getUserId().equals(getUserId())) {
                return error("无权修改该售后记录");
            }
            String target = afterSales.getServiceStatus();
            if (target != null && !target.isEmpty() && !"pending".equals(target) && !"cancelled".equals(target)) {
                return error("买家只能撤销待处理的售后申请");
            }
        }
        return toAjax(afterSalesService.updateAfterSales(afterSales));
    }

    /**
     * 删除售后
     */
    @PreAuthorize("@ss.hasPermi('manage:aftersales:remove') or @ss.hasRole('boss') or @ss.hasRole('admin')")
    @Log(title = "售后", businessType = BusinessType.DELETE)
    @DeleteMapping("/{afterSalesIds}")
    public AjaxResult remove(@PathVariable Long[] afterSalesIds) {
        return toAjax(afterSalesService.deleteAfterSalesByAfterSalesIds(afterSalesIds));
    }

    /**
     * 查询分配给当前工程师的售后列表
     */
    @PreAuthorize("@ss.hasRole('Aftersales') or @ss.hasRole('AfterSales') or @ss.hasPermi('manage:aftersales:my') or @ss.hasRole('boss') or @ss.hasRole('admin')")
    @GetMapping("/my")
    public TableDataInfo getMyAfterSales(AfterSales afterSales) {
        // 获取当前登录用户ID作为工程师ID（这里已经是 sys_user 的ID）
        Long engineerId = getUserId();
        afterSales.setEngineerId(engineerId);
        startPage();
        List<AfterSales> list = afterSalesService.selectAfterSalesList(afterSales);
        return getDataTable(list);
    }

    /**
     * 获取售后工程师列表（nick_name包含"售后工程师"的用户）
     * 注意：此接口使用专用的Mapper查询，完全绕过数据权限过滤，确保boss/admin角色可以读取所有用户
     */
    @PreAuthorize("@ss.hasRole('Aftersales') or @ss.hasRole('AfterSales') or @ss.hasRole('boss') or @ss.hasRole('admin')")
    @GetMapping("/engineers")
    public TableDataInfo getEngineers() {
        // 使用专用的Mapper查询，完全绕过数据权限过滤
        List<SysUser> engineers = aftersalesUserMapper.selectEngineersList();
        return getDataTable(engineers);
    }
}
