package com.ruoyi.manage.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.manage.domain.CartItems;

/**
 * 购物车Mapper接口
 *
 * @author ruoyi
 * @date 2025-10-20
 */
public interface CartItemsMapper
{
    /**
     * 查询购物车
     *
     * @param cartId 购物车主键
     * @return 购物车
     */
    public CartItems selectCartItemsByCartId(Long cartId);

    List<CartItems> lockForCheckout(@Param("userId") Long userId, @Param("cartIds") Long[] cartIds);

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
     * 删除购物车
     *
     * @param cartId 购物车主键
     * @return 结果
     */
    public int deleteCartItemsByCartId(Long cartId);

    /**
     * 批量删除购物车
     *
     * @param cartIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteCartItemsByCartIds(Long[] cartIds);

    /**
     * 根据用户ID查询购物车列表（包含商品信息）
     */
    public List<CartItems> selectCartItemsWithProductsByUserId(Long userId);

    /**
     * 根据用户ID和商品ID查询购物车项（只返回第一条）
     */
    public CartItems selectCartItemsByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);
    
    /**
     * 根据用户ID和商品ID查询所有购物车项（用于处理重复数据）
     */
    public List<CartItems> selectCartItemsListByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);
}