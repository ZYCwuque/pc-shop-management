import request from '@/utils/request'

// 查询商品列表
export function listProducts(query) {
    return request({
        url: '/manage/products/list',
        method: 'get',
        params: query
    })
}

// 查询商品详细
export function getProducts(productId) {
    return request({
        url: '/manage/products/' + productId,
        method: 'get'
    })
}

// 新增商品
export function addProducts(data) {
    return request({
        url: '/manage/products',
        method: 'post',
        data: data
    })
}

// 修改商品
export function updateProducts(data) {
    return request({
        url: '/manage/products',
        method: 'put',
        data: data
    })
}

// 删除商品
export function delProducts(productId) {
    return request({
        url: '/manage/products/' + productId,
        method: 'delete'
    })
}

// 上架商品
export function shelfProduct(productId) {
    return request({
        url: '/manage/products/' + productId + '/shelf',
        method: 'put'
    })
}

// 下架商品
export function unshelfProduct(productId) {
    return request({
        url: '/manage/products/' + productId + '/unshelf',
        method: 'put'
    })
}

// 获取分类统计信息
export function getCategoryStats() {
    return request({
        url: '/manage/products/category-stats',
        method: 'get'
    })
}