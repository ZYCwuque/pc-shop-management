import request from '@/utils/request'

// 查询购物车列表
export function listItems(query) {
    return request({
        url: '/manage/items/list',
        method: 'get',
        params: query
    })
}

// 查询购物车详细
export function getItems(cartId) {
    return request({
        url: '/manage/items/' + cartId,
        method: 'get'
    })
}

// 新增购物车
export function addItems(data) {
    return request({
        url: '/manage/items',
        method: 'post',
        data: data
    })
}

// 修改购物车
export function updateItems(data) {
    return request({
        url: '/manage/items',
        method: 'put',
        data: data
    })
}

// 删除购物车
export function delItems(cartId) {
    return request({
        url: '/manage/items/' + cartId,
        method: 'delete'
    })
}

// 添加到购物车
export function addToCart(data) {
    return request({
        url: '/manage/items/addToCart',
        method: 'post',
        data: data
    })
}

// 更新购物车数量
export function updateCartQuantity(cartId, quantity) {
    return request({
        url: `/manage/items/${cartId}/quantity`,
        method: 'put',
        params: { quantity }
    })
}

// 清空用户购物车
export function clearUserCart(userId) {
    return request({
        url: `/manage/items/user/${userId}`,
        method: 'delete'
    })
}

// 购物车结算
export function checkout(data) {
    return request({
        url: '/manage/items/checkout',
        method: 'post',
        data: data
    })
}

// 根据用户ID查询购物车
export function getCartByUserId(userId) {
    return request({
        url: `/manage/items/user/${userId}`,
        method: 'get'
    })
}