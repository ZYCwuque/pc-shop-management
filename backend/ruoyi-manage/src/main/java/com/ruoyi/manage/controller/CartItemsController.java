package com.ruoyi.manage.controller;

import java.util.List;
import java.util.Map;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.manage.domain.CartItems;
import com.ruoyi.manage.service.ICartItemsService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 购物车Controller
 *
 * @author ruoyi
 * @date 2025-10-20
 */
@RestController
@RequestMapping("/manage/items")
public class CartItemsController extends BaseController
{
    @Autowired
    private ICartItemsService cartItemsService;

    /**
     * 查询购物车列表
     */

    @GetMapping("/list")
    public TableDataInfo list(CartItems cartItems)
    {
        logger.info("查询购物车列表，参数：userId={}, productId={}, productName={}", 
            cartItems.getUserId(), cartItems.getProductId(), cartItems.getProductName());
        startPage();
        List<CartItems> list = cartItemsService.selectCartItemsList(cartItems);
        logger.info("查询到购物车记录数：{}", list.size());
        return getDataTable(list);
    }

    /**
     * 根据用户ID查询购物车列表（包含商品信息）
     */

    @GetMapping("/user/{userId}")
    public AjaxResult getCartByUserId(@PathVariable("userId") Long userId)
    {
        List<CartItems> list = cartItemsService.selectCartItemsWithProductsByUserId(userId);
        return AjaxResult.success(list);
    }

    /**
     * 导出购物车列表
     */

    @Log(title = "购物车", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CartItems cartItems)
    {
        List<CartItems> list = cartItemsService.selectCartItemsList(cartItems);
        ExcelUtil<CartItems> util = new ExcelUtil<CartItems>(CartItems.class);
        util.exportExcel(response, list, "购物车数据");
    }

    /**
     * 获取购物车详细信息
     */

    @GetMapping(value = "/{cartId}")
    public AjaxResult getInfo(@PathVariable("cartId") Long cartId)
    {
        return success(cartItemsService.selectCartItemsByCartId(cartId));
    }

    /**
     * 新增购物车
     */

    @Log(title = "购物车", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CartItems cartItems)
    {
        return toAjax(cartItemsService.insertCartItems(cartItems));
    }

    /**
     * 添加到购物车
     */

    @Log(title = "添加到购物车", businessType = BusinessType.INSERT)
    @PostMapping("/addToCart")
    public AjaxResult addToCart(@RequestBody CartItems cartItems)
    {
        try {
            logger.info("收到添加购物车请求：userId={}, productId={}, quantity={}", 
                cartItems.getUserId(), cartItems.getProductId(), cartItems.getQuantity());
            int result = cartItemsService.addToCart(cartItems);
            logger.info("添加购物车结果：result={}", result);
            return toAjax(result);
        } catch (RuntimeException e) {
            logger.error("添加购物车失败：", e);
            return error(e.getMessage());
        }
    }

    /**
     * 修改购物车
     */

    @Log(title = "购物车", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CartItems cartItems)
    {
        return toAjax(cartItemsService.updateCartItems(cartItems));
    }

    /**
     * 更新购物车商品数量
     */

    @Log(title = "更新购物车数量", businessType = BusinessType.UPDATE)
    @PutMapping("/{cartId}/quantity")
    public AjaxResult updateQuantity(@PathVariable("cartId") Long cartId, @RequestParam Long quantity)
    {
        try {
            int result = cartItemsService.updateCartItemQuantity(cartId, quantity);
            return toAjax(result);
        } catch (RuntimeException e) {
            return error(e.getMessage());
        }
    }

    /**
     * 删除购物车
     */

    @Log(title = "购物车", businessType = BusinessType.DELETE)
    @DeleteMapping("/{cartIds}")
    public AjaxResult remove(@PathVariable Long[] cartIds)
    {
        return toAjax(cartItemsService.deleteCartItemsByCartIds(cartIds));
    }

    /**
     * 清空用户购物车
     */

    @Log(title = "清空购物车", businessType = BusinessType.DELETE)
    @DeleteMapping("/user/{userId}")
    public AjaxResult clearUserCart(@PathVariable("userId") Long userId)
    {
        return toAjax(cartItemsService.clearUserCart(userId));
    }

    /**
     * 购物车结算生成订单
     */

    @Log(title = "购物车结算", businessType = BusinessType.OTHER)
    @PostMapping("/checkout")
    public AjaxResult checkout(@RequestBody Map<String, Object> params)
    {
        try {
            Long userId = Long.valueOf(params.get("userId").toString());

            // 修复类型转换问题
            Object cartIdsObj = params.get("cartIds");
            Long[] cartIds;

            if (cartIdsObj instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> cartIdsList = (List<Object>) cartIdsObj;
                cartIds = new Long[cartIdsList.size()];
                for (int i = 0; i < cartIdsList.size(); i++) {
                    Object id = cartIdsList.get(i);
                    if (id instanceof Integer) {
                        cartIds[i] = ((Integer) id).longValue();
                    } else if (id instanceof Long) {
                        cartIds[i] = (Long) id;
                    } else {
                        cartIds[i] = Long.valueOf(id.toString());
                    }
                }
            } else if (cartIdsObj instanceof Long[]) {
                cartIds = (Long[]) cartIdsObj;
            } else {
                return error("购物车项参数格式错误");
            }

            String receiverInfo = (String) params.get("receiverInfo");

            // 验证参数
            if (userId == null) {
                return error("用户ID不能为空");
            }
            if (cartIds == null || cartIds.length == 0) {
                return error("请选择要结算的商品");
            }
            if (receiverInfo == null || receiverInfo.trim().isEmpty()) {
                return error("收货信息不能为空");
            }

            Map<String, Object> result = cartItemsService.checkout(userId, cartIds, receiverInfo);
            return AjaxResult.success("结算成功", result);
        } catch (NumberFormatException e) {
            return error("用户ID格式错误");
        } catch (RuntimeException e) {
            return error(e.getMessage());
        } catch (Exception e) {
            logger.error("结算失败", e);
            return error("结算失败: " + e.getMessage());
        }
    }
}