/**
 * 电脑店运营驾驶舱纯计算与格式化工具
 * 保持零框架、零网络依赖，以便在 Node 中直接进行单元测试验证。
 */

import {
  DEFAULT_CATEGORY_MAP,
  LOW_STOCK_THRESHOLD,
  ORDER_STATUS_ORDER,
  getOrderStatusMeta,
  CHART_PALETTE
} from './constants.js'

/** 安全数值转换 */
export function toNumber(value, fallback = 0) {
  if (value === null || value === undefined || value === '') return fallback
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

/** 安全日期解析（兼容 'YYYY-MM-DD HH:mm:ss'、ISO、时间戳、Date） */
export function parseDateSafe(input) {
  if (!input) return null
  if (input instanceof Date) {
    return Number.isNaN(input.getTime()) ? null : input
  }
  if (typeof input === 'number') {
    const d = new Date(input)
    return Number.isNaN(d.getTime()) ? null : d
  }
  const raw = String(input).trim()
  if (!raw) return null
  // 兼容 Safari/旧解析器，将 'YYYY-MM-DD HH:mm:ss' 转换为 'YYYY-MM-DDTHH:mm:ss'
  const normalized = raw.includes('T') ? raw : raw.replace(' ', 'T')
  const parsed = new Date(normalized)
  if (!Number.isNaN(parsed.getTime())) return parsed
  const fallback = new Date(raw.replace(/-/g, '/'))
  return Number.isNaN(fallback.getTime()) ? null : fallback
}

/** 本地日期键 YYYY-MM-DD */
export function formatDateKey(dateInput) {
  const date = parseDateSafe(dateInput)
  if (!date) return ''
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 短日期标签 MM-DD */
export function formatShortDate(dateKey) {
  if (!dateKey || typeof dateKey !== 'string') return ''
  const parts = dateKey.split('-')
  if (parts.length < 3) return dateKey
  return `${parts[1]}-${parts[2]}`
}

/** 紧凑日期时间显示 MM-DD HH:mm */
export function formatDateTimeCompact(input) {
  const date = parseDateSafe(input)
  if (!date) return '--'
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const hh = String(date.getHours()).padStart(2, '0')
  const mm = String(date.getMinutes()).padStart(2, '0')
  return `${m}-${d} ${hh}:${mm}`
}

/** 格式化千分位整数 */
export function formatNumber(value) {
  const num = Math.round(toNumber(value, 0))
  return num.toLocaleString('zh-CN')
}

/** 格式化人民币金额 */
export function formatCurrency(value, options = {}) {
  const { decimals = 0, showSymbol = true } = options
  const num = toNumber(value, 0)
  const formatted = num.toLocaleString('zh-CN', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals
  })
  return showSymbol ? `¥${formatted}` : formatted
}

/** 构建分类代码 -> 分类名称映射 */
export function buildCategoryNameMap(categories = []) {
  const map = { ...DEFAULT_CATEGORY_MAP }
  if (Array.isArray(categories)) {
    categories.forEach(item => {
      if (!item || typeof item !== 'object') return
      const code = item.categoryCode || item.code
      const name = item.categoryName || item.name
      if (code && name) {
        map[String(code).trim()] = String(name).trim()
      }
    })
  }
  return map
}

/** 解析分类中文名 */
export function resolveCategoryName(categoryCode, categoryNameMap = DEFAULT_CATEGORY_MAP) {
  if (!categoryCode) return '未分类'
  const key = String(categoryCode).trim()
  return categoryNameMap[key] || DEFAULT_CATEGORY_MAP[key] || key
}

/** 归一化订单行中的商品展示名称 */
export function extractOrderProductText(order) {
  if (!order) return '电脑配件商品'
  if (order.productNameDisplay) return String(order.productNameDisplay)
  if (Array.isArray(order.orderItems) && order.orderItems.length > 0) {
    const first = order.orderItems[0]?.productName || order.orderItems[0]?.name || '商品'
    return order.orderItems.length > 1 ? `${first} 等 ${order.orderItems.length} 件` : first
  }
  return '详见订单明细'
}

/** 是否计入有效 GMV 的订单状态（排除已取消与已退货） */
export function isEffectiveOrder(order) {
  if (!order) return false
  const status = String(order.orderStatus || '').trim()
  return status !== 'cancelled' && status !== 'returned'
}

/** 计算同比/环比百分比，当基期为 0 时返回 null 由 UI 展示友好文案 */
export function computeDeltaRate(current, previous) {
  const curr = toNumber(current, 0)
  const prev = toNumber(previous, 0)
  if (prev <= 0) return curr > 0 ? null : 0
  return Number((((curr - prev) / prev) * 100).toFixed(1))
}

/** 获取基准日期当天 00:00:00 */
function startOfDay(refDate = new Date()) {
  const d = new Date(refDate.getTime())
  d.setHours(0, 0, 0, 0)
  return d
}

/**
 * 聚合 4 大核心 KPI 指标
 */
export function aggregateKpis({
  products = [],
  orders = [],
  aftersales = [],
  totals = {},
  lowStockThreshold = LOW_STOCK_THRESHOLD,
  referenceDate = new Date()
} = {}) {
  const safeProducts = Array.isArray(products) ? products : []
  const safeOrders = Array.isArray(orders) ? orders : []
  const safeAftersales = Array.isArray(aftersales) ? aftersales : []

  const totalProducts = Math.max(toNumber(totals.products, safeProducts.length), safeProducts.length)
  const onShelfProducts = safeProducts.filter(p => Number(p?.status) === 1).length
  const offShelfProducts = Math.max(safeProducts.length - onShelfProducts, 0)
  const lowStockProducts = safeProducts.filter(p => {
    const qty = toNumber(p?.stockQuantity, 0)
    return Number(p?.status) === 1 && qty <= lowStockThreshold
  }).length
  const outOfStockProducts = safeProducts.filter(p => {
    const qty = toNumber(p?.stockQuantity, 0)
    return Number(p?.status) === 1 && qty <= 0
  }).length
  const onShelfRate = safeProducts.length > 0
    ? Number(((onShelfProducts / safeProducts.length) * 100).toFixed(1))
    : 0

  const totalOrders = Math.max(toNumber(totals.orders, safeOrders.length), safeOrders.length)
  const pendingShipmentOrders = safeOrders.filter(o => o?.orderStatus === 'to_ship').length
  const shippedOrders = safeOrders.filter(o => o?.orderStatus === 'shipped').length
  const effectiveOrders = safeOrders.filter(isEffectiveOrder)
  const gmv = effectiveOrders.reduce((sum, o) => sum + Math.max(toNumber(o?.totalAmount, 0), 0), 0)
  const avgOrderValue = effectiveOrders.length > 0 ? gmv / effectiveOrders.length : 0

  // 近 7 天 vs 前 7 天环比（用于 KPI 卡片趋势徽标）
  const today = startOfDay(referenceDate)
  const msPerDay = 86400000
  let recent7Gmv = 0
  let prev7Gmv = 0
  let recent7Orders = 0
  let prev7Orders = 0

  safeOrders.forEach(order => {
    const d = parseDateSafe(order?.createTime)
    if (!d) return
    const dayStart = startOfDay(d)
    const diffDays = Math.round((today.getTime() - dayStart.getTime()) / msPerDay)
    const amount = isEffectiveOrder(order) ? Math.max(toNumber(order?.totalAmount, 0), 0) : 0
    if (diffDays >= 0 && diffDays < 7) {
      recent7Orders += 1
      recent7Gmv += amount
    } else if (diffDays >= 7 && diffDays < 14) {
      prev7Orders += 1
      prev7Gmv += amount
    }
  })

  const gmvWowRate = computeDeltaRate(recent7Gmv, prev7Gmv)
  const orderWowRate = computeDeltaRate(recent7Orders, prev7Orders)

  const totalAftersales = Math.max(toNumber(totals.aftersales, safeAftersales.length), safeAftersales.length)
  const pendingAftersales = safeAftersales.filter(a => a?.serviceStatus === 'pending' || a?.serviceStatus === 'processing').length
  const completedAftersales = safeAftersales.filter(a => a?.serviceStatus === 'completed').length
  const aftersalesResolveRate = safeAftersales.length > 0
    ? Number(((completedAftersales / safeAftersales.length) * 100).toFixed(1))
    : 0

  return {
    totalProducts,
    onShelfProducts,
    offShelfProducts,
    onShelfRate,
    lowStockProducts,
    outOfStockProducts,
    totalOrders,
    pendingShipmentOrders,
    shippedOrders,
    effectiveOrderCount: effectiveOrders.length,
    gmv: Number(gmv.toFixed(2)),
    avgOrderValue: Number(avgOrderValue.toFixed(2)),
    recent7Gmv: Number(recent7Gmv.toFixed(2)),
    recent7Orders,
    gmvWowRate,
    orderWowRate,
    totalAftersales,
    pendingAftersales,
    completedAftersales,
    aftersalesResolveRate,
    isOrderSampled: toNumber(totals.orders, 0) > safeOrders.length,
    isProductSampled: toNumber(totals.products, 0) > safeProducts.length,
    isAftersalesSampled: toNumber(totals.aftersales, 0) > safeAftersales.length
  }
}

/**
 * 构建近 N 天（默认 7/14 天）订单量与销售额组合趋势数据
 */
export function buildTrendSeries(orders = [], days = 7, referenceDate = new Date()) {
  const safeDays = days === 14 ? 14 : 7
  const today = startOfDay(referenceDate)
  const msPerDay = 86400000
  const bucketMap = new Map()
  const dateKeys = []

  for (let i = safeDays - 1; i >= 0; i -= 1) {
    const d = new Date(today.getTime() - i * msPerDay)
    const key = formatDateKey(d)
    dateKeys.push(key)
    bucketMap.set(key, { orderCount: 0, effectiveCount: 0, salesAmount: 0 })
  }

  if (Array.isArray(orders)) {
    orders.forEach(order => {
      const key = formatDateKey(order?.createTime)
      if (!bucketMap.has(key)) return
      const bucket = bucketMap.get(key)
      bucket.orderCount += 1
      if (isEffectiveOrder(order)) {
        bucket.effectiveCount += 1
        bucket.salesAmount += Math.max(toNumber(order?.totalAmount, 0), 0)
      }
    })
  }

  const orderCounts = []
  const salesAmounts = []
  const effectiveCounts = []

  dateKeys.forEach(key => {
    const bucket = bucketMap.get(key)
    orderCounts.push(bucket.orderCount)
    effectiveCounts.push(bucket.effectiveCount)
    salesAmounts.push(Number(bucket.salesAmount.toFixed(2)))
  })

  return {
    days: safeDays,
    dateKeys,
    labels: dateKeys.map(formatShortDate),
    orderCounts,
    effectiveCounts,
    salesAmounts,
    totalPeriodOrders: orderCounts.reduce((a, b) => a + b, 0),
    totalPeriodSales: Number(salesAmounts.reduce((a, b) => a + b, 0).toFixed(2))
  }
}

/**
 * 构建订单状态分布环形图数据
 */
export function buildOrderStatusDistribution(orders = []) {
  const safeOrders = Array.isArray(orders) ? orders : []
  const counter = new Map()

  safeOrders.forEach(order => {
    const status = String(order?.orderStatus || 'unknown').trim()
    counter.set(status, (counter.get(status) || 0) + 1)
  })

  const orderedKeys = [
    ...ORDER_STATUS_ORDER.filter(k => counter.has(k)),
    ...Array.from(counter.keys()).filter(k => !ORDER_STATUS_ORDER.includes(k))
  ]

  const total = safeOrders.length
  const items = orderedKeys.map(key => {
    const value = counter.get(key)
    const meta = getOrderStatusMeta(key)
    return {
      key,
      name: meta.label,
      value,
      percent: total > 0 ? Number(((value / total) * 100).toFixed(1)) : 0,
      color: meta.color
    }
  })

  return { total, items }
}

/**
 * 构建商品分类占比环形图数据（优先使用后端 /manage/products/category-stats）
 */
export function buildCategoryDistribution(products = [], categoryStats = null, categoryNameMap = DEFAULT_CATEGORY_MAP) {
  const map = new Map()

  if (Array.isArray(categoryStats) && categoryStats.length > 0) {
    categoryStats.forEach(stat => {
      if (!stat) return
      const code = stat.categoryName || stat.category || 'unknown'
      const count = toNumber(stat.productCount ?? stat.count, 0)
      if (count <= 0) return
      const label = resolveCategoryName(code, categoryNameMap)
      map.set(label, (map.get(label) || 0) + count)
    })
  } else if (Array.isArray(products)) {
    products.forEach(product => {
      const code = product?.category || '未分类'
      const label = resolveCategoryName(code, categoryNameMap)
      map.set(label, (map.get(label) || 0) + 1)
    })
  }

  const sorted = Array.from(map.entries()).sort((a, b) => b[1] - a[1])
  const total = sorted.reduce((sum, [, count]) => sum + count, 0)

  const items = sorted.map(([name, value], index) => ({
    key: name,
    name,
    value,
    percent: total > 0 ? Number(((value / total) * 100).toFixed(1)) : 0,
    color: CHART_PALETTE[index % CHART_PALETTE.length]
  }))

  return { total, items }
}

/**
 * 构建双栏待办运营列表
 */
export function buildTodoLists({
  products = [],
  orders = [],
  aftersales = [],
  categoryNameMap = DEFAULT_CATEGORY_MAP,
  lowStockThreshold = LOW_STOCK_THRESHOLD,
  orderLimit = 6,
  productLimit = 4,
  afterSalesLimit = 4
} = {}) {
  const safeProducts = Array.isArray(products) ? products : []
  const safeOrders = Array.isArray(orders) ? orders : []
  const safeAftersales = Array.isArray(aftersales) ? aftersales : []

  const getTimeValue = value => {
    const d = parseDateSafe(value)
    return d ? d.getTime() : 0
  }

  // 左栏：优先待发货订单，按创建时间倒序
  const pendingOrdersAll = safeOrders
    .filter(o => o?.orderStatus === 'to_ship')
    .sort((a, b) => getTimeValue(b.createTime) - getTimeValue(a.createTime))

  const pendingOrders = pendingOrdersAll.slice(0, orderLimit).map(order => ({
    id: order.orderId,
    orderNumber: order.orderNumber || `#${order.orderId ?? '--'}`,
    productText: extractOrderProductText(order),
    amount: toNumber(order.totalAmount, 0),
    status: order.orderStatus || 'to_ship',
    createTime: order.createTime,
    userName: order.userName || ''
  }))

  // 右栏上部：低库存/缺货商品（仅在售，按库存升序）
  const lowStockAll = safeProducts
    .filter(p => Number(p?.status) === 1 && toNumber(p?.stockQuantity, 0) <= lowStockThreshold)
    .sort((a, b) => toNumber(a.stockQuantity, 0) - toNumber(b.stockQuantity, 0))

  const lowStockItems = lowStockAll.slice(0, productLimit).map(product => {
    const stock = Math.max(Math.round(toNumber(product.stockQuantity, 0)), 0)
    return {
      id: product.productId,
      productName: product.productName || '未命名商品',
      brand: product.brand || '',
      categoryLabel: resolveCategoryName(product.category, categoryNameMap),
      stock,
      severity: stock === 0 ? 'out' : stock <= 3 ? 'critical' : 'low',
      price: toNumber(product.price, 0)
    }
  })

  // 右栏下部：最新待处理售后单
  const pendingAftersalesAll = safeAftersales
    .filter(a => a?.serviceStatus === 'pending' || a?.serviceStatus === 'processing')
    .sort((a, b) => getTimeValue(b.createTime) - getTimeValue(a.createTime))

  const pendingAftersales = pendingAftersalesAll.slice(0, afterSalesLimit).map(item => ({
    id: item.afterSalesId,
    orderNumber: item.orderNumber || `订单#${item.orderId ?? '--'}`,
    userName: item.userName || '客户',
    serviceType: item.serviceType || 'repair',
    serviceStatus: item.serviceStatus || 'pending',
    problemDescription: item.problemDescription || '等待工程师排查处理',
    scheduledDate: item.scheduledDate || '',
    createTime: item.createTime
  }))

  return {
    pendingOrders,
    pendingOrdersTotal: pendingOrdersAll.length,
    lowStockItems,
    lowStockTotal: lowStockAll.length,
    pendingAftersales,
    pendingAftersalesTotal: pendingAftersalesAll.length
  }
}

/**
 * 汇总驾驶舱完整视图模型（真实接口数据与演示数据共享同一计算管线）
 */
export function buildCockpitSnapshot(rawData = {}, options = {}) {
  const {
    products = [],
    orders = [],
    aftersales = [],
    categories = [],
    categoryStats = null,
    totals = {}
  } = rawData

  const lowStockThreshold = options.lowStockThreshold ?? LOW_STOCK_THRESHOLD
  const referenceDate = options.referenceDate ?? new Date()
  const categoryNameMap = buildCategoryNameMap(categories)

  return {
    categoryNameMap,
    kpis: aggregateKpis({
      products,
      orders,
      aftersales,
      totals,
      lowStockThreshold,
      referenceDate
    }),
    trend7: buildTrendSeries(orders, 7, referenceDate),
    trend14: buildTrendSeries(orders, 14, referenceDate),
    orderDistribution: buildOrderStatusDistribution(orders),
    categoryDistribution: buildCategoryDistribution(products, categoryStats, categoryNameMap),
    todos: buildTodoLists({
      products,
      orders,
      aftersales,
      categoryNameMap,
      lowStockThreshold
    })
  }
}
