package com.ruoyi.manage.mapper;

import java.util.List;
import com.ruoyi.manage.domain.Category;

/**
 * 商品分类Mapper接口
 */
public interface CategoryMapper {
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
     * 删除商品分类
     */
    public int deleteCategoryByCategoryId(Long categoryId);

    /**
     * 批量删除商品分类
     */
    public int deleteCategoryByCategoryIds(Long[] categoryIds);

    /**
     * 根据分类代码查询分类
     */
    public Category selectCategoryByCode(String categoryCode);

    /**
     * 根据分类名称查询分类
     */
    public Category selectCategoryByName(String categoryName);

    /**
     * 查询所有启用的分类
     */
    public List<Category> selectAllEnabledCategories();
}