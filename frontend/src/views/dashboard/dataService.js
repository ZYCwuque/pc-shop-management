/**
 * 电脑店运营驾驶舱数据服务层
 *
 * 设计要点：
 * 1. 严禁修改全局 axios 拦截器 (src/utils/request.js)。
 * 2. 在调用会弹出全局 ElMessage / ElMessageBox 的 src/api/manage/* 之前，
 *    先用原生 fetch（带短超时）做静默探活，确认后端可达且当前会话有效。
 * 3. 探测通过后再正式调用现有 src/api/manage/ 列表接口汇总真实 KPI 与图表。
 * 4. 若后端离线、超时或无授权，平滑降级为清晰标注的「演示样例数据」，绝不白屏报错。
 */

import { listProducts, getCategoryStats } from '@/api/manage/products'
import { listOrders, listMyOrders } from '@/api/manage/orders'
import { listAftersales, listMyAftersales } from '@/api/manage/aftersales'
import { getEnabledCategories } from '@/api/manage/category'
import { getToken } from '@/utils/auth'
import { createDemoRawData } from './mockData'
import { buildCockpitSnapshot } from './metrics'

const PROBE_TIMEOUT_MS = 2500
const LIST_PAGE_SIZE = 500

function normalizeRoleKeys(roles) {
  if (!roles) return []
  const list = Array.isArray(roles) ? roles : Array.from(roles || [])
  return list
    .map(r => {
      if (typeof r === 'object' && r !== null) {
        return String(r.roleKey || r.role_key || r.key || '').trim().toLowerCase()
      }
      return String(r || '').trim().toLowerCase()
    })
    .filter(Boolean)
}

function getApiBaseUrl() {
  return import.meta.env.VITE_APP_BASE_API || '/dev-api'
}

/**
 * 静默探测后端连通性与会话状态（不触发 request.js 全局错误弹窗）
 */
async function probeBackendAvailability() {
  const token = getToken()
  if (!token) {
    return { available: false, reason: '当前未检测到登录凭证，已切换为演示样例视图' }
  }

  const controller = typeof AbortController !== 'undefined' ? new AbortController() : null
  const timer = controller ? setTimeout(() => controller.abort(), PROBE_TIMEOUT_MS) : null

  try {
    const url = `${getApiBaseUrl()}/manage/products/list?pageNum=1&pageSize=1`
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${token}`,
        Accept: 'application/json'
      },
      signal: controller ? controller.signal : undefined
    })

    if (!response.ok) {
      return {
        available: false,
        reason: `后端接口响应异常（HTTP ${response.status}），已自动降级为演示样例数据`
      }
    }

    const contentType = response.headers.get('content-type') || ''
    if (!contentType.includes('application/json')) {
      return {
        available: false,
        reason: '未检测到有效后端服务，已自动降级为演示样例数据'
      }
    }

    const payload = await response.json()
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      return {
        available: false,
        reason: payload.code === 401
          ? '当前会话未授权或已过期，已自动降级为演示样例数据'
          : `后端返回状态 ${payload.code}，已自动降级为演示样例数据`
      }
    }

    return { available: true, reason: '' }
  } catch (err) {
    const isTimeout = err?.name === 'AbortError'
    return {
      available: false,
      reason: isTimeout
        ? '后端服务连接超时，已自动降级为演示样例数据'
        : '后端服务当前离线，已自动降级为演示样例数据'
    }
  } finally {
    if (timer) clearTimeout(timer)
  }
}

function extractRows(res) {
  if (!res) return []
  if (Array.isArray(res.rows)) return res.rows
  if (Array.isArray(res.data)) return res.data
  if (Array.isArray(res)) return res
  return []
}

function extractTotal(res, fallbackLength) {
  const raw = res?.total
  return typeof raw === 'number' && Number.isFinite(raw) ? raw : fallbackLength
}

function buildDemoResult(reason) {
  const now = new Date()
  const rawData = createDemoRawData(now)
  return {
    mode: 'demo',
    isLive: false,
    isFallback: Boolean(reason),
    scopeLabel: '门店运营样例',
    notice: reason || '当前处于演示视图，展示用于预览与联调的模拟运营数据',
    snapshot: buildCockpitSnapshot(rawData, { referenceDate: now }),
    updatedAt: now
  }
}

/**
 * 加载运营驾驶舱数据
 * @param {object} options
 * @param {'auto'|'live'|'demo'} options.preferMode 期望数据模式
 * @param {Array} options.roles 当前用户角色集合
 */
export async function loadCockpitData({ preferMode = 'auto', roles = [] } = {}) {
  if (preferMode === 'demo') {
    return buildDemoResult('')
  }

  const probe = await probeBackendAvailability()
  if (!probe.available) {
    return buildDemoResult(probe.reason)
  }

  const roleKeys = normalizeRoleKeys(roles)
  const isManager = roleKeys.includes('admin') || roleKeys.includes('boss')
  const useMyAftersales = !isManager && roleKeys.includes('aftersales')
  const useMyOrders = !isManager && roleKeys.includes('buyer')

  const ordersTask = useMyOrders
    ? listMyOrders({ pageNum: 1, pageSize: LIST_PAGE_SIZE })
    : listOrders({ pageNum: 1, pageSize: LIST_PAGE_SIZE })

  const aftersalesTask = useMyAftersales
    ? listMyAftersales({ pageNum: 1, pageSize: LIST_PAGE_SIZE })
    : listAftersales({ pageNum: 1, pageSize: LIST_PAGE_SIZE })

  const settled = await Promise.allSettled([
    listProducts({ pageNum: 1, pageSize: LIST_PAGE_SIZE }),
    ordersTask,
    aftersalesTask,
    getEnabledCategories(),
    getCategoryStats()
  ])

  const [productsRes, ordersRes, aftersalesRes, categoriesRes, categoryStatsRes] = settled

  const productsOk = productsRes.status === 'fulfilled'
  const ordersOk = ordersRes.status === 'fulfilled'
  const aftersalesOk = aftersalesRes.status === 'fulfilled'

  // 若全部核心接口均失败，则平滑降级
  if (!productsOk && !ordersOk && !aftersalesOk) {
    return buildDemoResult('业务接口暂时不可用，已自动降级为演示样例数据')
  }

  const products = productsOk ? extractRows(productsRes.value) : []
  const orders = ordersOk ? extractRows(ordersRes.value) : []
  const aftersales = aftersalesOk ? extractRows(aftersalesRes.value) : []
  const categories = categoriesRes.status === 'fulfilled' ? extractRows(categoriesRes.value) : []
  const categoryStats = categoryStatsRes.status === 'fulfilled' ? extractRows(categoryStatsRes.value) : null

  const partialWarnings = []
  if (!productsOk) partialWarnings.push('商品')
  if (!ordersOk) partialWarnings.push('订单')
  if (!aftersalesOk) partialWarnings.push('售后')

  const scopeLabel = useMyOrders
    ? '个人订单视角'
    : useMyAftersales
      ? '工程师工单视角'
      : '全店实时数据'

  const now = new Date()
  return {
    mode: 'live',
    isLive: true,
    isFallback: false,
    scopeLabel,
    notice: partialWarnings.length > 0
      ? `部分模块（${partialWarnings.join('、')}）暂无数据权限或暂未返回，其余指标已按实时数据汇总`
      : '',
    snapshot: buildCockpitSnapshot(
      {
        products,
        orders,
        aftersales,
        categories,
        categoryStats,
        totals: {
          products: productsOk ? extractTotal(productsRes.value, products.length) : 0,
          orders: ordersOk ? extractTotal(ordersRes.value, orders.length) : 0,
          aftersales: aftersalesOk ? extractTotal(aftersalesRes.value, aftersales.length) : 0
        }
      },
      { referenceDate: now }
    ),
    updatedAt: now
  }
}
