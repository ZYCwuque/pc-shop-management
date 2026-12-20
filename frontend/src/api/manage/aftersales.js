// 文件: src/api/manage/aftersales.js
import request from '@/utils/request'

// 查询售后列表
export function listAftersales(query) {
    return request({
        url: '/manage/aftersales/list',
        method: 'get',
        params: query
    })
}

// 查询售后详细
export function getAftersales(afterSalesId) {
    return request({
        url: '/manage/aftersales/' + afterSalesId,
        method: 'get'
    })
}

// 新增售后
export function addAftersales(data) {
    return request({
        url: '/manage/aftersales',
        method: 'post',
        data: data
    })
}

// 修改售后
export function updateAftersales(data) {
    return request({
        url: '/manage/aftersales',
        method: 'put',
        data: data
    })
}

// 删除售后
export function delAftersales(afterSalesIds) {
    return request({
        url: '/manage/aftersales/' + (Array.isArray(afterSalesIds) ? afterSalesIds.join(',') : afterSalesIds),
        method: 'delete'
    })
}

// 查询我的售后记录
export function listMyAftersales(query) {
    return request({
        url: '/manage/aftersales/my',
        method: 'get',
        params: query
    })
}

// 获取售后工程师列表（nick_name包含"售后工程师"的用户）
export function listEngineers() {
    return request({
        url: '/manage/aftersales/engineers',
        method: 'get'
    })
}

// 根据订单ID查询售后记录
export function listAftersalesByOrderId(orderId) {
    return request({
        url: '/manage/aftersales/list',
        method: 'get',
        params: { orderId: orderId }
    })
}