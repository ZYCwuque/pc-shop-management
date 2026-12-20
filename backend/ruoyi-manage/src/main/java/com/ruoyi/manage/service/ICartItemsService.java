package com.ruoyi.manage.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.manage.domain.CartItems;

/**
 * 购物车Service接口
 *
 * @author ruoyi
 * @date 2025-10-20
 */
public interface ICartItemsService
{
    /**
     * 查询购物车
     *
     * @param cartId 购物车主键
     * @return 购物车
     */
    public CartItems selectCartItemsByCartId(Long cartId);

    /**
     * 查询购物车列表
     *
     * @param cartItems 购物车
     * @return 购物车集合
     */
    public List<CartItems> selectCartItemsList(CartItems cartItems);

    /**
     * 新增购物车
     *
     * @param cartItems 购物车
     * @return 结果
     */
    public int insertCartItems(CartItems cartItems);

    /**
     * 修改购物车
     *
     * @param cartItems 购物车
     * @return 结果
     */
    public int updateCartItems(CartItems cartItems);

    /**
     * 批量删除购物车
     *
     * @param cartIds 需要删除的购物车主键集合
     * @return 结果
     */
    public int deleteCartItemsByCartIds(Long[] cartIds);

    /**
     * 删除购物车信息
     *
     * @param cartId 购物车主键
     * @return 结果
     */
    public int deleteCartItemsByCartId(Long cartId);

    /**
     * 根据用户ID查询购物车列表（包含商品信息）
     */
    public List<CartItems> selectCartItemsWithProductsByUserId(Long userId);

    /**
     * 添加到购物车
     */
    public int addToCart(CartItems cartItems);

    /**
     * 更新购物车商品数量
     */
    public int updateCartItemQuantity(Long cartId, Long quantity);

    /**
     * 清空用户购物车
     */
    public int clearUserCart(Long userId);

    /**
     * 结算购物车生成订单
     */
    public Map<String, Object> checkout(Long userId, Long[] cartIds, String receiverInfo);
}