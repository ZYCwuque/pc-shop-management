package com.ruoyi.manage.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.manage.mapper.CategoryMapper;
import com.ruoyi.manage.mapper.ProductsMapper;
import com.ruoyi.manage.domain.Category;
import com.ruoyi.manage.domain.Products;
import com.ruoyi.manage.service.ICategoryService;

/**
 * 商品分类Service业务层处理
 */
@Service
public class CategoryServiceImpl implements ICategoryService
{
    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private ProductsMapper productsMapper;

    /**
     * 查询商品分类
     *
     * @param categoryId 商品分类主键
     * @return 商品分类
     */
    @Override
    public Category selectCategoryByCategoryId(Long categoryId)
    {
        return categoryMapper.selectCategoryByCategoryId(categoryId);
    }

    /**
     * 查询商品分类列表
     *
     * @param category 商品分类
     * @return 商品分类
     */
    @Override
    public List<Category> selectCategoryList(Category category)
    {
        return categoryMapper.selectCategoryList(category);
    }

    /**
     * 新增商品分类
     *
     * @param category 商品分类
     * @return 结果
     */
    @Override
    public int insertCategory(Category category)
    {
        category.setCreateTime(DateUtils.getNowDate());
        return categoryMapper.insertCategory(category);
    }

    /**
     * 修改商品分类
     *
     * @param category 商品分类
     * @return 结果
     */
    @Override
    public int updateCategory(Category category)
    {
        // 检查是否要将分类状态改为禁用
        if (category.getStatus() != null && category.getStatus() == 0) {
            // 获取原始分类信息
            Category originalCategory = categoryMapper.selectCategoryByCategoryId(category.getCategoryId());
            if (originalCategory != null && originalCategory.getStatus() == 1) {
                // 如果原始状态是启用，现在要改为禁用，检查是否有商品
                if (hasProductsInCategory(originalCategory.getCategoryCode())) {
                    throw new RuntimeException("分类【" + originalCategory.getCategoryName() + "】下存在商品，无法禁用");
                }
            }
        }

        category.setUpdateTime(DateUtils.getNowDate());
        return categoryMapper.updateCategory(category);
    }

    /**
     * 批量删除商品分类
     *
     * @param categoryIds 需要删除的商品分类主键
     * @return 结果
     */
    @Override
    public int deleteCategoryByCategoryIds(Long[] categoryIds)
    {
        // 检查每个分类下是否有商品
        for (Long categoryId : categoryIds) {
            Category category = categoryMapper.selectCategoryByCategoryId(categoryId);
            if (category != null && hasProductsInCategory(category.getCategoryCode())) {
                throw new RuntimeException("分类【" + category.getCategoryName() + "】下存在商品，无法删除");
            }
        }
        return categoryMapper.deleteCategoryByCategoryIds(categoryIds);
    }

    /**
     * 删除商品分类信息
     *
     * @param categoryId 商品分类主键
     * @return 结果
     */
    @Override
    public int deleteCategoryByCategoryId(Long categoryId)
    {
        Category category = categoryMapper.selectCategoryByCategoryId(categoryId);
        if (category != null && hasProductsInCategory(category.getCategoryCode())) {
            throw new RuntimeException("分类【" + category.getCategoryName() + "】下存在商品，无法删除");
        }
        return categoryMapper.deleteCategoryByCategoryId(categoryId);
    }

    /**
     * 根据分类代码查询分类
     *
     * @param categoryCode 分类代码
     * @return 分类信息
     */
    @Override
    public Category selectCategoryByCode(String categoryCode)
    {
        return categoryMapper.selectCategoryByCode(categoryCode);
    }

    /**
     * 查询所有启用的分类
     *
     * @return 分类列表
     */
    @Override
    public List<Category> selectAllEnabledCategories()
    {
        return categoryMapper.selectAllEnabledCategories();
    }

    /**
     * 检查分类代码是否唯一
     *
     * @param category 分类信息
     * @return 结果
     */
    @Override
    public boolean checkCategoryCodeUnique(Category category)
    {
        Long categoryId = category.getCategoryId() == null ? -1L : category.getCategoryId();
        Category info = categoryMapper.selectCategoryByCode(category.getCategoryCode());
        if (info != null && info.getCategoryId().longValue() != categoryId.longValue())
        {
            return false;
        }
        return true;
    }

    /**
     * 检查分类名称是否唯一
     *
     * @param category 分类信息
     * @return 结果
     */
    @Override
    public boolean checkCategoryNameUnique(Category category)
    {
        Long categoryId = category.getCategoryId() == null ? -1L : category.getCategoryId();
        Category info = categoryMapper.selectCategoryByName(category.getCategoryName());
        if (info != null && info.getCategoryId().longValue() != categoryId.longValue())
        {
            return false;
        }
        return true;
    }

    /**
     * 检查分类下是否有商品
     *
     * @param categoryCode 分类代码
     * @return 结果
     */
    @Override
    public boolean hasProductsInCategory(String categoryCode)
    {
        Products query = new Products();
        query.setCategory(categoryCode);
        List<Products> products = productsMapper.selectProductsList(query);
        return products != null && !products.isEmpty();
    }

    /**
     * 获取分类下的商品数量
     *
     * @param categoryCode 分类代码
     * @return 商品数量
     */
    @Override
    public int countProductsInCategory(String categoryCode)
    {
        Products query = new Products();
        query.setCategory(categoryCode);
        List<Products> products = productsMapper.selectProductsList(query);
        return products != null ? products.size() : 0;
    }

    /**
     * 检查是否可以禁用分类
     *
     * @param categoryId 分类ID
     * @return 是否可以禁用
     */
    @Override
    public boolean canDisableCategory(Long categoryId) {
        Category category = categoryMapper.selectCategoryByCategoryId(categoryId);
        if (category == null) {
            return false;
        }
        return !hasProductsInCategory(category.getCategoryCode());
    }
}