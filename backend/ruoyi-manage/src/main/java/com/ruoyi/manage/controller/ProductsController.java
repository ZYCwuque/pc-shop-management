package com.ruoyi.manage.controller;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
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
import com.ruoyi.manage.domain.Products;
import com.ruoyi.manage.service.IProductsService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 商品Controller
 */
@RestController
@RequestMapping("/manage/products")
public class ProductsController extends BaseController
{
    @Autowired
    private IProductsService productsService;

    /**
     * 查询商品列表
     */

    @GetMapping("/list")
    public TableDataInfo list(Products products)
    {
        startPage();
        List<Products> list = productsService.selectProductsList(products);
        return getDataTable(list);
    }

    /**
     * 获取所有分类列表（从商品数据中提取）
     */

    @GetMapping("/categories")
    public AjaxResult getCategories()
    {
        List<Products> allProducts = productsService.selectProductsList(new Products());
        List<String> categories = allProducts.stream()
                .map(Products::getCategory)
                .filter(category -> category != null && !category.trim().isEmpty())
                .distinct()
                .collect(Collectors.toList());
        return AjaxResult.success(categories);
    }

    /**
     * 获取分类统计信息
     */

    @GetMapping("/category-stats")
    public AjaxResult getCategoryStats()
    {
        List<Products> allProducts = productsService.selectProductsList(new Products());
        Map<String, Long> categoryStats = allProducts.stream()
                .filter(product -> product.getCategory() != null && !product.getCategory().trim().isEmpty())
                .collect(Collectors.groupingBy(Products::getCategory, Collectors.counting()));

        List<Map<String, Object>> result = categoryStats.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> stat = new HashMap<>();
                    stat.put("categoryName", entry.getKey());
                    stat.put("productCount", entry.getValue());
                    return stat;
                })
                .collect(Collectors.toList());

        return AjaxResult.success(result);
    }

    /**
     * 更新商品分类（批量修改分类名称）
     */

    @Log(title = "商品分类", businessType = BusinessType.UPDATE)
    @PutMapping("/category")
    public AjaxResult updateProductCategory(@RequestBody Map<String, String> params)
    {
        String oldCategory = params.get("oldCategory");
        String newCategory = params.get("newCategory");

        if (oldCategory == null || newCategory == null) {
            return AjaxResult.error("参数不能为空");
        }

        int result = productsService.updateProductsCategory(oldCategory, newCategory);
        return toAjax(result);
    }

    /**
     * 删除分类（清空相关商品的分类字段）
     */

    @Log(title = "商品分类", businessType = BusinessType.DELETE)
    @DeleteMapping("/category/{categoryName}")
    public AjaxResult deleteCategory(@PathVariable String categoryName)
    {
        int result = productsService.clearProductsCategory(categoryName);
        return toAjax(result);
    }

    /**
     * 导出商品列表
     */

    @Log(title = "商品", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, Products products)
    {
        List<Products> list = productsService.selectProductsList(products);
        ExcelUtil<Products> util = new ExcelUtil<Products>(Products.class);
        util.exportExcel(response, list, "商品数据");
    }

    /**
     * 获取商品详细信息
     */

    @GetMapping(value = "/{productId}")
    public AjaxResult getInfo(@PathVariable("productId") Long productId)
    {
        return success(productsService.selectProductsByProductId(productId));
    }

    /**
     * 新增商品
     */

    @Log(title = "商品", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Products products)
    {
        return toAjax(productsService.insertProducts(products));
    }

    /**
     * 修改商品
     */

    @Log(title = "商品", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Products products)
    {
        return toAjax(productsService.updateProducts(products));
    }

    /**
     * 删除商品
     */

    @Log(title = "商品", businessType = BusinessType.DELETE)
    @DeleteMapping("/{productIds}")
    public AjaxResult remove(@PathVariable Long[] productIds)
    {
        return toAjax(productsService.deleteProductsByProductIds(productIds));
    }

    /**
     * 上架商品
     */

    @Log(title = "商品上架", businessType = BusinessType.UPDATE)
    @PutMapping("/{productId}/shelf")
    public AjaxResult shelfProduct(@PathVariable("productId") Long productId)
    {
        try {
            System.out.println("上架商品接口被调用，商品ID: " + productId);
            Products product = productsService.selectProductsByProductId(productId);
            if (product == null) {
                return AjaxResult.error("商品不存在");
            }
            System.out.println("上架前状态: " + product.getStatus());
            product.setStatus(1L); // 1表示上架
            int result = productsService.updateProducts(product);
            System.out.println("上架操作结果: " + result);
            if (result > 0) {
                return AjaxResult.success("上架成功");
            } else {
                return AjaxResult.error("上架失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return AjaxResult.error("上架操作异常: " + e.getMessage());
        }
    }

    /**
     * 下架商品
     */

    @Log(title = "商品下架", businessType = BusinessType.UPDATE)
    @PutMapping("/{productId}/unshelf")
    public AjaxResult unshelfProduct(@PathVariable("productId") Long productId)
    {
        try {
            System.out.println("下架商品接口被调用，商品ID: " + productId);
            Products product = productsService.selectProductsByProductId(productId);
            if (product == null) {
                return AjaxResult.error("商品不存在");
            }
            System.out.println("下架前状态: " + product.getStatus());
            product.setStatus(0L); // 0表示下架
            int result = productsService.updateProducts(product);
            System.out.println("下架操作结果: " + result);
            if (result > 0) {
                return AjaxResult.success("下架成功");
            } else {
                return AjaxResult.error("下架失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return AjaxResult.error("下架操作异常: " + e.getMessage());
        }
    }

    /**
     * 获取商品统计信息
     */

    @GetMapping("/stats")
    public AjaxResult getProductStats()
    {
        List<Products> allProducts = productsService.selectProductsList(new Products());

        long totalProducts = allProducts.size();
        long onShelfProducts = allProducts.stream().filter(p -> p.getStatus() == 1).count();
        long outOfStockProducts = allProducts.stream().filter(p -> p.getStockQuantity() != null && p.getStockQuantity() == 0).count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProducts", totalProducts);
        stats.put("onShelfProducts", onShelfProducts);
        stats.put("outOfStockProducts", outOfStockProducts);
        stats.put("offShelfProducts", totalProducts - onShelfProducts);

        return AjaxResult.success(stats);
    }
}