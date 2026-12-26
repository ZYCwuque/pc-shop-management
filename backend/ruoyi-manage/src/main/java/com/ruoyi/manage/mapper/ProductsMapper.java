package com.ruoyi.manage.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.manage.domain.Products;

/**
 * 商品Mapper接口
 */
public interface ProductsMapper
{
    /**
     * 查询商品
     */
    public Products selectProductsByProductId(Long productId);

    /**
     * 查询商品列表
     */
    public List<Products> selectProductsList(Products products);

    /**
     * 新增商品
     */
    public int insertProducts(Products products);

    /**
     * 修改商品
     */
    public int updateProducts(Products products);

    int deductStock(@Param("productId") Long productId, @Param("quantity") Long quantity);

    int restoreStock(@Param("productId") Long productId, @Param("quantity") Long quantity);

    int updateProductsCategory(@Param("oldCategory") String oldCategory, @Param("newCategory") String newCategory);

    /**
     * 删除商品
     */
    public int deleteProductsByProductId(Long productId);

    /**
     * 批量删除商品
     */
    public int deleteProductsByProductIds(Long[] productIds);

    /**
     * 根据分类名称查询商品
     */
    public List<Products> selectProductsByCategory(String category);

    /**
     * 查询所有分类
     */
    public List<String> selectAllCategories();

    /**
     * 根据分类统计商品数量
     */
    public List<Map<String, Object>> countProductsByCategory();

    /**
     * 更新商品状态
     */
    public int updateProductStatus(@Param("productId") Long productId, @Param("status") Long status);

    /**
     * 批量更新商品状态
     */
    public int batchUpdateProductStatus(Long[] productIds, Long status);

    /**
     * 更新商品库存
     */
    public int updateProductStock(Long productId, Long stockQuantity);

    /**
     * 批量更新商品库存
     */
    public int batchUpdateProductStock(List<Products> products);

    /**
     * 查询库存预警商品
     */
    public List<Products> selectStockAlertProducts(Long alertQuantity);

    /**
     * 根据品牌查询商品
     */
    public List<Products> selectProductsByBrand(String brand);

    /**
     * 搜索商品
     */
    public List<Products> searchProducts(String keyword);

    /**
     * 获取商品统计信息
     */
    @MapKey("statKey")
    public Map<String, Object> selectProductStats();

    /**
     * 获取热门商品
     */
    public List<Products> selectHotProducts(Long limit);

    /**
     * 获取新品上市
     */
    public List<Products> selectNewProducts(Long limit);

    /**
     * 根据价格范围查询商品
     */
    public List<Products> selectProductsByPriceRange(Double minPrice, Double maxPrice);

    /**
     * 根据状态查询商品数量
     */
    public Long countProductsByStatus(Long status);

    /**
     * 检查商品名称是否存在
     */
    public int checkProductNameUnique(String productName);

    /**
     * 检查商品名称是否存在（排除当前商品）
     */
    public int checkProductNameUniqueExcludeSelf(String productName, Long productId);
}