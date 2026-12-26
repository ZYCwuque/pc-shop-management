package com.ruoyi.manage.service;

import java.util.List;
import com.ruoyi.manage.domain.Products;

/**
 * 商品Service接口
 */
public interface IProductsService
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

    /** 上下架只修改状态，避免覆盖并发结算后的库存。 */
    int updateProductStatus(Long productId, Long status);

    /**
     * 批量删除商品
     */
    public int deleteProductsByProductIds(Long[] productIds);

    /**
     * 删除商品信息
     */
    public int deleteProductsByProductId(Long productId);

    /**
     * 更新商品分类（批量修改分类名称）
     */
    public int updateProductsCategory(String oldCategory, String newCategory);

    /**
     * 清空指定分类的商品分类字段
     */
    public int clearProductsCategory(String categoryName);
}