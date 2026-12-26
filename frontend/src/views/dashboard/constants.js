/**
 * 电脑店运营驾驶舱常量与业务状态映射
 * 所有路由路径均核对自 sql/book-mis.sql (sys_menu) 与 src/views/manage/
 */

export const LOW_STOCK_THRESHOLD = 10

export const DEFAULT_CATEGORY_MAP = {
  desktop: '台式机',
  laptop: '笔记本电脑',
  monitor: '显示屏',
  keyboard: '键盘',
  mouse: '鼠标'
}

export const ORDER_STATUS_META = {
  to_ship: { label: '待发货', tagType: 'warning', color: '#D97706' },
  shipped: { label: '已发货', tagType: 'success', color: '#16A34A' },
  cancelled: { label: '已取消', tagType: 'info', color: '#94A3B8' },
  returned: { label: '已退货', tagType: 'danger', color: '#DC2626' }
}

export const ORDER_STATUS_ORDER = ['to_ship', 'shipped', 'cancelled', 'returned']

export const AFTER_SALES_STATUS_META = {
  pending: { label: '待处理', tagType: 'warning', color: '#D97706' },
  processing: { label: '处理中', tagType: 'primary', color: '#2563EB' },
  completed: { label: '已完成', tagType: 'success', color: '#16A34A' },
  cancelled: { label: '已取消', tagType: 'info', color: '#94A3B8' },
  rejected: { label: '已拒绝', tagType: 'danger', color: '#DC2626' }
}

export const SERVICE_TYPE_META = {
  repair: { label: '维修服务', tagType: 'warning' },
  return: { label: '退货服务', tagType: 'danger' },
  exchange: { label: '换货服务', tagType: 'info' },
  consultation: { label: '技术咨询', tagType: 'success' }
}

/** 顶部快捷入口（与实际动态菜单路由保持一致） */
export const QUICK_NAV_ITEMS = [
  {
    key: 'products',
    label: '商品管理',
    path: '/manage/products',
    icon: 'Goods',
    type: 'default'
  },
  {
    key: 'orders',
    label: '订单管理',
    path: '/manage/orders',
    icon: 'List',
    type: 'default'
  },
  {
    key: 'aftersales',
    label: '售后管理',
    path: '/manage/aftersales',
    icon: 'Service',
    type: 'default'
  },
  {
    key: 'mall',
    label: '商城首页',
    path: '/manage/products2',
    icon: 'Shop',
    type: 'primary'
  }
]

export const CHART_PALETTE = [
  '#2563EB',
  '#0D9488',
  '#D97706',
  '#6366F1',
  '#DC2626',
  '#64748B',
  '#0EA5E9',
  '#10B981'
]

export const STATUS_COLORS = {
  primary: '#2563EB',
  success: '#16A34A',
  warning: '#D97706',
  danger: '#DC2626',
  info: '#64748B',
  teal: '#0D9488'
}

export function getOrderStatusMeta(status) {
  return ORDER_STATUS_META[status] || {
    label: status ? String(status) : '未知状态',
    tagType: 'info',
    color: '#94A3B8'
  }
}

export function getAfterSalesStatusMeta(status) {
  return AFTER_SALES_STATUS_META[status] || {
    label: status ? String(status) : '未知状态',
    tagType: 'info',
    color: '#94A3B8'
  }
}

export function getServiceTypeMeta(type) {
  return SERVICE_TYPE_META[type] || {
    label: type ? String(type) : '其他服务',
    tagType: 'info'
  }
}
