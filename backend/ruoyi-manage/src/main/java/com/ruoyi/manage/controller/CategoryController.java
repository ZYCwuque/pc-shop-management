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
import com.ruoyi.manage.domain.Category;
import com.ruoyi.manage.service.ICategoryService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 商品分类Controller
 */
@RestController
@RequestMapping("/manage/category")
public class CategoryController extends BaseController
{
    @Autowired
    private ICategoryService categoryService;

    /**
     * 查询商品分类列表
     */

    @GetMapping("/list")
    public TableDataInfo list(Category category)
    {
        startPage();
        List<Category> list = categoryService.selectCategoryList(category);
        return getDataTable(list);
    }

    /**
     * 导出商品分类列表
     */

    @Log(title = "商品分类", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Category category)
    {
        List<Category> list = categoryService.selectCategoryList(category);
        ExcelUtil<Category> util = new ExcelUtil<Category>(Category.class);
        util.exportExcel(response, list, "商品分类数据");
    }

    /**
     * 获取商品分类详细信息
     */

    @GetMapping(value = "/{categoryId}")
    public AjaxResult getInfo(@PathVariable("categoryId") Long categoryId)
    {
        return success(categoryService.selectCategoryByCategoryId(categoryId));
    }

    /**
     * 新增商品分类
     */

    @Log(title = "商品分类", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Category category)
    {
        if (!categoryService.checkCategoryCodeUnique(category))
        {
            return error("新增分类'" + category.getCategoryCode() + "'失败，分类代码已存在");
        }
        if (!categoryService.checkCategoryNameUnique(category))
        {
            return error("新增分类'" + category.getCategoryName() + "'失败，分类名称已存在");
        }
        return toAjax(categoryService.insertCategory(category));
    }

    /**
     * 修改商品分类
     */

    @Log(title = "商品分类", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Category category)
    {
        if (!categoryService.checkCategoryCodeUnique(category))
        {
            return error("修改分类'" + category.getCategoryCode() + "'失败，分类代码已存在");
        }
        if (!categoryService.checkCategoryNameUnique(category))
        {
            return error("修改分类'" + category.getCategoryName() + "'失败，分类名称已存在");
        }
        return toAjax(categoryService.updateCategory(category));
    }

    /**
     * 删除商品分类
     */

    @Log(title = "商品分类", businessType = BusinessType.DELETE)
    @DeleteMapping("/{categoryIds}")
    public AjaxResult remove(@PathVariable Long[] categoryIds)
    {
        try {
            return toAjax(categoryService.deleteCategoryByCategoryIds(categoryIds));
        } catch (RuntimeException e) {
            return error(e.getMessage());
        } catch (Exception e) {
            return error("删除分类失败");
        }
    }

    /**
     * 获取所有启用的分类
     */
    @GetMapping("/enabled")
    public AjaxResult getEnabledCategories()
    {
        List<Category> categories = categoryService.selectAllEnabledCategories();
        return success(categories);
    }

    /**
     * 检查分类下是否有商品
     */

    @GetMapping("/checkProducts/{categoryCode}")
    public AjaxResult checkProductsInCategory(@PathVariable String categoryCode)
    {
        boolean hasProducts = categoryService.hasProductsInCategory(categoryCode);
        int productCount = categoryService.countProductsInCategory(categoryCode);
        return success(new CheckResult(hasProducts, productCount));
    }

    // 内部类用于返回检查结果
    private static class CheckResult {
        private boolean hasProducts;
        private int productCount;

        public CheckResult(boolean hasProducts, int productCount) {
            this.hasProducts = hasProducts;
            this.productCount = productCount;
        }

        public boolean isHasProducts() {
            return hasProducts;
        }

        public int getProductCount() {
            return productCount;
        }
    }
}