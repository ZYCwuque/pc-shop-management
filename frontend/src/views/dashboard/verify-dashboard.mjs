/**
 * 电脑店运营驾驶舱自动化验证脚本（单元测试 + 静态合规校验）
 * 运行方式：node D:\RuoYi0\frontend\src\views\dashboard\verify-dashboard.mjs
 */

import assert from 'node:assert/strict'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

import {
  LOW_STOCK_THRESHOLD,
  QUICK_NAV_ITEMS,
  ORDER_STATUS_ORDER
} from './constants.js'
import { createDemoRawData } from './mockData.js'
import {
  buildCockpitSnapshot,
  buildTrendSeries,
  buildOrderStatusDistribution,
  buildCategoryDistribution,
  aggregateKpis,
  parseDateSafe,
  formatCurrency,
  computeDeltaRate,
  resolveCategoryName
} from './metrics.js'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const viewsDir = path.resolve(__dirname, '..')
const indexVuePath = path.join(viewsDir, 'index.vue')

let passed = 0
function test(name, fn) {
  fn()
  passed += 1
  console.log(`  [PASS] ${name}`)
}

console.log('1) 单元测试：指标聚合、边界值与数据自洽性')

const fixedRef = new Date('2026-12-26T16:00:00')
const demoRaw = createDemoRawData(fixedRef)
const demoSnap = buildCockpitSnapshot(demoRaw, { referenceDate: fixedRef })

test('演示数据包含商品/订单/售后/分类且规模合理', () => {
  assert.ok(demoRaw.products.length >= 15, '商品样本数应 >= 15')
  assert.ok(demoRaw.orders.length >= 25, '订单样本数应 >= 25')
  assert.ok(demoRaw.aftersales.length >= 5, '售后样本数应 >= 5')
  assert.ok(demoRaw.categories.length >= 4, '分类样本数应 >= 4')
})

test('KPI 在售数/低库存/缺货与原始数据完全一致', () => {
  const expectedOnShelf = demoRaw.products.filter(p => p.status === 1).length
  const expectedLow = demoRaw.products.filter(p => p.status === 1 && p.stockQuantity <= LOW_STOCK_THRESHOLD).length
  const expectedOut = demoRaw.products.filter(p => p.status === 1 && p.stockQuantity === 0).length
  assert.equal(demoSnap.kpis.onShelfProducts, expectedOnShelf)
  assert.equal(demoSnap.kpis.lowStockProducts, expectedLow)
  assert.equal(demoSnap.kpis.outOfStockProducts, expectedOut)
  assert.equal(demoSnap.todos.lowStockTotal, expectedLow)
  assert.ok(expectedLow > 0 && expectedOut > 0, '演示样例应包含低库存和缺货记录')
})

test('GMV 剔除已取消与已退货订单，与有效订单金额之和严格相等', () => {
  const manualGmv = demoRaw.orders
    .filter(o => o.orderStatus !== 'cancelled' && o.orderStatus !== 'returned')
    .reduce((sum, o) => sum + o.totalAmount, 0)
  assert.equal(demoSnap.kpis.gmv, manualGmv)
})

test('待发货数量在 KPI、分布图、待办角标三处严格一致', () => {
  const toShipSlice = demoSnap.orderDistribution.items.find(i => i.key === 'to_ship')
  assert.ok(toShipSlice, '分布图应包含待发货分类')
  assert.equal(demoSnap.kpis.pendingShipmentOrders, toShipSlice.value)
  assert.equal(demoSnap.todos.pendingOrdersTotal, toShipSlice.value)
})

test('7 天 / 14 天趋势序列长度准确且订单量之和匹配桶统计', () => {
  assert.equal(demoSnap.trend7.labels.length, 7)
  assert.equal(demoSnap.trend7.orderCounts.length, 7)
  assert.equal(demoSnap.trend7.salesAmounts.length, 7)
  assert.equal(demoSnap.trend14.labels.length, 14)
  assert.equal(demoSnap.trend14.totalPeriodOrders, demoRaw.orders.length)
  assert.equal(demoSnap.trend14.totalPeriodSales, demoSnap.kpis.gmv)
})

test('订单分布与分类占比总和精确匹配', () => {
  const orderSum = demoSnap.orderDistribution.items.reduce((s, i) => s + i.value, 0)
  assert.equal(orderSum, demoRaw.orders.length)
  const catSum = demoSnap.categoryDistribution.items.reduce((s, i) => s + i.value, 0)
  assert.equal(catSum, demoRaw.products.length)
  assert.ok(demoSnap.categoryDistribution.items.every(i => !/^[a-z]+$/.test(i.name)), '分类标签应为中文名称')
})

test('空数据与异常字段不会抛错或产生 NaN', () => {
  const emptySnap = buildCockpitSnapshot({}, { referenceDate: fixedRef })
  assert.equal(emptySnap.kpis.totalProducts, 0)
  assert.equal(emptySnap.kpis.gmv, 0)
  assert.equal(emptySnap.kpis.pendingAftersales, 0)
  assert.equal(emptySnap.trend7.labels.length, 7)
  assert.equal(emptySnap.orderDistribution.items.length, 0)
  assert.equal(emptySnap.categoryDistribution.items.length, 0)

  const dirtyKpis = aggregateKpis({
    products: [{ status: 1, stockQuantity: null }, { status: 0, stockQuantity: 0 }],
    orders: [
      { orderStatus: 'shipped', totalAmount: -100, createTime: 'invalid-date' },
      { orderStatus: 'cancelled', totalAmount: 9999, createTime: '2026-12-25 10:00:00' },
      { orderStatus: 'returned', totalAmount: 500, createTime: '2026-12-24 10:00:00' },
      { orderStatus: 'shipped', totalAmount: 3000, createTime: null }
    ],
    aftersales: [{ serviceStatus: 'pending' }, { serviceStatus: 'processing' }, { serviceStatus: 'completed' }],
    referenceDate: fixedRef
  })
  assert.equal(dirtyKpis.gmv, 3000)
  assert.equal(dirtyKpis.pendingAftersales, 2)
  assert.equal(dirtyKpis.outOfStockProducts, 1)
  assert.equal(Number.isNaN(dirtyKpis.avgOrderValue), false)
})

test('日期解析、环比、货币格式化与分类回退正确', () => {
  assert.ok(parseDateSafe('2026-12-26 14:30:00') instanceof Date)
  assert.equal(parseDateSafe('not-a-date'), null)
  assert.equal(computeDeltaRate(120, 100), 20)
  assert.equal(computeDeltaRate(50, 0), null)
  assert.equal(computeDeltaRate(0, 0), 0)
  assert.equal(formatCurrency(12345.6), '¥12,346')
  assert.equal(resolveCategoryName('laptop'), '笔记本电脑')
  assert.equal(resolveCategoryName('gpu'), 'gpu')
})

test('快捷入口路由均为真实菜单路径', () => {
  const validPaths = new Set(['/manage/products', '/manage/orders', '/manage/aftersales', '/manage/products2', '/manage/products1', '/manage/items', '/manage/orders2'])
  assert.equal(QUICK_NAV_ITEMS.length, 4)
  QUICK_NAV_ITEMS.forEach(item => {
    assert.ok(validPaths.has(item.path), `非法快捷路由: ${item.path}`)
  })
})

console.log('\n2) 静态校验：旧文案清除、ECharts 销毁、路由与响应式检查')

const indexContent = fs.readFileSync(indexVuePath, 'utf8')
const componentDir = path.join(__dirname, 'components')
const componentFiles = fs.readdirSync(componentDir).filter(f => f.endsWith('.vue'))

test('index.vue 彻底清除旧若依框架广告文案与错误技术栈描述', () => {
  const forbiddenPhrases = [
    '若依后台管理框架',
    '访问码云',
    'ruoyi.vip',
    'QQ群',
    'Vuex',
    'Element-ui',
    '支付宝信息',
    '更新日志'
  ]
  forbiddenPhrases.forEach(phrase => {
    assert.ok(!indexContent.includes(phrase), `index.vue 仍包含旧文案: ${phrase}`)
  })
  assert.ok(indexContent.includes('name="Index"'), '应保留组件名 Index 兼容 keep-alive')
})

test('所有图表组件实现 ResizeObserver、onBeforeUnmount 和 dispose()', () => {
  const chartFiles = ['TrendChartCard.vue', 'DistributionChartCard.vue']
  chartFiles.forEach(file => {
    const content = fs.readFileSync(path.join(componentDir, file), 'utf8')
    assert.ok(content.includes('echarts.init'), `${file} 缺少 echarts.init`)
    assert.ok(content.includes('ResizeObserver'), `${file} 缺少 ResizeObserver`)
    assert.ok(content.includes('onBeforeUnmount'), `${file} 缺少 onBeforeUnmount`)
    assert.ok(content.includes('.dispose()'), `${file} 缺少 dispose()`)
    assert.ok(content.includes('onActivated'), `${file} 缺少 onActivated resize 兜底`)
  })
})

test('dataService.js 真实复用 src/api/manage/ 且具备静默探测降级', () => {
  const svc = fs.readFileSync(path.join(__dirname, 'dataService.js'), 'utf8')
  assert.ok(svc.includes("@/api/manage/products"))
  assert.ok(svc.includes("@/api/manage/orders"))
  assert.ok(svc.includes("@/api/manage/aftersales"))
  assert.ok(svc.includes("@/api/manage/category"))
  assert.ok(svc.includes('AbortController'), '应带请求超时控制')
  assert.ok(svc.includes('Promise.allSettled'), '应容错单个接口失败')
  assert.ok(svc.includes('buildDemoResult'), '应提供平滑降级')
})

test('KPI 与组件遵循等宽数字与暗黑模式样式', () => {
  const allVue = [indexContent, ...componentFiles.map(f => fs.readFileSync(path.join(componentDir, f), 'utf8'))]
  assert.ok(allVue.some(c => c.includes('tabular-nums')), '应使用 tabular-nums 等宽数字')
  assert.ok(allVue.every(c => !c.includes('console.error(')), '不应随意产生 console.error')
  assert.ok(ORDER_STATUS_ORDER.includes('to_ship'))
})

test('buildTrendSeries 排除无效日期且支持 14 天窗口', () => {
  const s = buildTrendSeries([{ orderStatus: 'shipped', totalAmount: 100, createTime: 'bad' }], 14, fixedRef)
  assert.equal(s.labels.length, 14)
  assert.equal(s.totalPeriodOrders, 0)
})

test('buildOrderStatusDistribution 与 buildCategoryDistribution 兼容额外状态与无 categoryStats', () => {
  const od = buildOrderStatusDistribution([{ orderStatus: 'custom_state' }])
  assert.equal(od.total, 1)
  assert.equal(od.items[0].name, 'custom_state')

  const cd = buildCategoryDistribution([{ category: 'laptop' }, { category: 'laptop' }, { category: 'mouse' }], null)
  assert.equal(cd.total, 3)
  assert.equal(cd.items[0].name, '笔记本电脑')
  assert.equal(cd.items[0].value, 2)
})

console.log(`\n全部校验通过：${passed} 项测试 0 失败。`)
