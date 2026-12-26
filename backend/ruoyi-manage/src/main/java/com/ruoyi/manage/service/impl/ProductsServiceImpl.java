package com.ruoyi.manage.service.impl;

import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.manage.mapper.ProductsMapper;
import com.ruoyi.manage.domain.Products;
import com.ruoyi.manage.service.IProductsService;

/**
 * 商品Service业务层处理
 */
@Service
public class ProductsServiceImpl implements IProductsService
{
    @Autowired
    private ProductsMapper productsMapper;

    /**
     * 查询商品
     */
    @Override
    public Products selectProductsByProductId(Long productId)
    {
        return productsMapper.selectProductsByProductId(productId);
    }

    /**
     * 查询商品列表
     */
    @Override
    public List<Products> selectProductsList(Products products)
    {
        return productsMapper.selectProductsList(products);
    }

    /**
     * 新增商品
     */
    @Override
    public int insertProducts(Products products)
    {
        validateStock(products);
        products.setCreateTime(DateUtils.getNowDate());
        return productsMapper.insertProducts(products);
    }

    /**
     * 修改商品
     */
    @Override
    public int updateProducts(Products products)
    {
        validateStock(products);
        return productsMapper.updateProducts(products);
    }

    @Override
    public int updateProductStatus(Long productId, Long status) {
        return productsMapper.updateProductStatus(productId, status);
    }

    private void validateStock(Products products) {
        if (products.getStockQuantity() != null && products.getStockQuantity() < 0) {
            throw new ServiceException("库存不能为负数");
        }
    }

    /**
     * 批量删除商品
     */
    @Override
    public int deleteProductsByProductIds(Long[] productIds)
    {
        return productsMapper.deleteProductsByProductIds(productIds);
    }

    /**
     * 删除商品信息
     */
    @Override
    public int deleteProductsByProductId(Long productId)
    {
        return productsMapper.deleteProductsByProductId(productId);
    }

    /**
     * 更新商品分类（批量修改分类名称）
     */
    @Override
    public int updateProductsCategory(String oldCategory, String newCategory) {
        return productsMapper.updateProductsCategory(oldCategory, newCategory);
    }

    @Override
    public int clearProductsCategory(String categoryName) {
        return productsMapper.updateProductsCategory(categoryName, null);
    }
}
