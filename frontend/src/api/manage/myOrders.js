// 文件: src/api/manage/myOrders.js
import request from '@/utils/request'

// 查询我的订单列表
export function listMyOrders(query) {
    return request({
        url: '/manage/orders/my',
        method: 'get',
        params: query
    })
}

// 查询订单详细
export function getOrders(orderId) {
    return request({
        url: '/manage/orders/' + orderId,
        method: 'get'
    })
}