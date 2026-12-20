package com.ruoyi.manage.service;

import java.util.List;
import com.ruoyi.manage.domain.Category;

/**
 * 商品分类Service接口
 */
public interface ICategoryService {
    /**
     * 查询商品分类
     */
    public Category selectCategoryByCategoryId(Long categoryId);

    /**
     * 查询商品分类列表
     */
    public List<Category> selectCategoryList(Category category);

    /**
     * 新增商品分类
     */
    public int insertCategory(Category category);

    /**
     * 修改商品分类
     */
    public int updateCategory(Category category);

    /**
     * 批量删除商品分类
     */
    public int deleteCategoryByCategoryIds(Long[] categoryIds);

    /**
     * 删除商品分类信息
     */
    public int deleteCategoryByCategoryId(Long categoryId);

    /**
     * 根据分类代码查询分类
     */
    public Category selectCategoryByCode(String categoryCode);

    /**
     * 查询所有启用的分类
     */
    public List<Category> selectAllEnabledCategories();

    /**
     * 检查分类代码是否唯一
     */
    public boolean checkCategoryCodeUnique(Category category);

    /**
     * 检查分类名称是否唯一
     */
    public boolean checkCategoryNameUnique(Category category);

    /**
     * 检查分类下是否有商品
     */
    public boolean hasProductsInCategory(String categoryCode);

    /**
     * 获取分类下的商品数量
     */
    public int countProductsInCategory(String categoryCode);

    /**
     * 检查是否可以禁用分类
     */
    public boolean canDisableCategory(Long categoryId);
}