<template>
  <section class="kpi-grid" aria-label="核心运营指标">
    <article
      v-for="card in cards"
      :key="card.key"
      class="kpi-card"
      :class="[`accent-${card.accent}`, { 'is-clickable': Boolean(card.routePath) }]"
      :tabindex="card.routePath ? 0 : -1"
      @click="handleCardClick(card)"
      @keydown.enter="handleCardClick(card)"
    >
      <div class="kpi-top">
        <span class="kpi-label">{{ card.label }}</span>
        <span class="kpi-icon" :class="`icon-${card.accent}`" aria-hidden="true">
          <el-icon :size="18">
            <component :is="card.icon" />
          </el-icon>
        </span>
      </div>

      <div class="kpi-value-row">
        <span class="kpi-value tabular-nums">{{ card.value }}</span>
        <span v-if="card.unit" class="kpi-unit">{{ card.unit }}</span>
      </div>

      <div class="kpi-footer">
        <span class="kpi-badge tabular-nums" :class="`badge-${card.badgeTone}`">
          {{ card.badgeText }}
        </span>
        <span class="kpi-sub tabular-nums">{{ card.subText }}</span>
      </div>

      <div class="kpi-bar" aria-hidden="true">
        <div
          class="kpi-bar-fill"
          :class="`fill-${card.accent}`"
          :style="{ width: `${card.progress}%` }"
        />
      </div>
    </article>
  </section>
</template>

<script setup name="KpiCards">
import { computed } from 'vue'
import { Box, ShoppingBag, Wallet, Service } from '@element-plus/icons-vue'
import { formatCurrency, formatNumber } from '../metrics'
import { LOW_STOCK_THRESHOLD } from '../constants'

const props = defineProps({
  kpis: {
    type: Object,
    required: true
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['navigate'])

function formatWowBadge(rate, fallbackLabel = '较前7日持平') {
  if (rate === null || rate === undefined) {
    return { text: '新增活跃', tone: 'success' }
  }
  if (rate > 0) {
    return { text: `较前7日 +${rate}%`, tone: 'success' }
  }
  if (rate < 0) {
    return { text: `较前7日 ${rate}%`, tone: 'danger' }
  }
  return { text: fallbackLabel, tone: 'neutral' }
}

const cards = computed(() => {
  const k = props.kpis || {}

  const stockBadgeTone = k.outOfStockProducts > 0
    ? 'danger'
    : k.lowStockProducts > 0
      ? 'warning'
      : 'success'

  const stockBadgeText = k.lowStockProducts > 0
    ? `预警 ${formatNumber(k.lowStockProducts)} 件${k.outOfStockProducts > 0 ? `（缺货 ${k.outOfStockProducts}）` : ''}`
    : '库存状态健康'

  const orderBadgeTone = k.pendingShipmentOrders > 0 ? 'warning' : 'success'
  const orderBadgeText = k.pendingShipmentOrders > 0
    ? `待发货 ${formatNumber(k.pendingShipmentOrders)} 单`
    : '全部已安排发货'

  const gmvDelta = formatWowBadge(k.gmvWowRate)
  const orderFulfillRate = k.totalOrders > 0
    ? Math.min(100, Math.round(((k.totalOrders - k.pendingShipmentOrders) / k.totalOrders) * 100))
    : 100

  const aftersalesTone = k.pendingAftersales > 0 ? 'danger' : 'success'
  const aftersalesBadge = k.pendingAftersales > 0
    ? `需优先跟进`
    : '无积压工单'

  return [
    {
      key: 'products',
      label: '在售商品总数',
      value: formatNumber(k.onShelfProducts),
      unit: 'SKU',
      accent: 'blue',
      icon: Box,
      badgeTone: stockBadgeTone,
      badgeText: stockBadgeText,
      subText: `共 ${formatNumber(k.totalProducts)} 件 · 阈值≤${LOW_STOCK_THRESHOLD}`,
      progress: Math.max(4, Math.min(100, Number(k.onShelfRate) || 0)),
      routePath: '/manage/products'
    },
    {
      key: 'orders',
      label: '累计订单量',
      value: formatNumber(k.totalOrders),
      unit: '单',
      accent: 'teal',
      icon: ShoppingBag,
      badgeTone: orderBadgeTone,
      badgeText: orderBadgeText,
      subText: `近7日 ${formatNumber(k.recent7Orders)} 单`,
      progress: Math.max(4, orderFulfillRate),
      routePath: '/manage/orders'
    },
    {
      key: 'gmv',
      label: '成交额 GMV',
      value: formatCurrency(k.gmv, { decimals: 0 }),
      unit: '',
      accent: 'indigo',
      icon: Wallet,
      badgeTone: gmvDelta.tone,
      badgeText: gmvDelta.text,
      subText: `客单均价 ${formatCurrency(k.avgOrderValue, { decimals: 0 })}`,
      progress: Math.max(8, k.gmv > 0 ? Math.min(100, Math.round(((k.recent7Gmv || 0) / k.gmv) * 100)) : 8),
      routePath: '/manage/orders'
    },
    {
      key: 'aftersales',
      label: '待处理售后单',
      value: formatNumber(k.pendingAftersales),
      unit: '单',
      accent: k.pendingAftersales > 0 ? 'amber' : 'teal',
      icon: Service,
      badgeTone: aftersalesTone,
      badgeText: aftersalesBadge,
      subText: `累计 ${formatNumber(k.totalAftersales)} · 完结率 ${k.aftersalesResolveRate ?? 0}%`,
      progress: Math.max(4, Math.min(100, Number(k.aftersalesResolveRate) || 0)),
      routePath: '/manage/aftersales'
    }
  ]
})

function handleCardClick(card) {
  if (card.routePath) {
    emit('navigate', { path: card.routePath, label: card.label })
  }
}
</script>

<style scoped lang="scss">
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi-card {
  position: relative;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 18px 20px 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;

  &.is-clickable {
    cursor: pointer;

    &:hover,
    &:focus-visible {
      transform: translateY(-1px);
      border-color: var(--el-color-primary-light-5);
      box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
      outline: none;
    }
  }
}

.kpi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.kpi-label {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--el-text-color-secondary);
}

.kpi-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.icon-blue {
    color: #2563eb;
    background: rgba(37, 99, 235, 0.1);
  }

  &.icon-teal {
    color: #0d9488;
    background: rgba(13, 148, 136, 0.1);
  }

  &.icon-indigo {
    color: #4f46e5;
    background: rgba(79, 70, 229, 0.1);
  }

  &.icon-amber {
    color: #d97706;
    background: rgba(217, 119, 6, 0.12);
  }
}

.kpi-value-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  min-width: 0;
}

.kpi-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.02em;
  color: var(--el-text-color-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kpi-unit {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--el-text-color-secondary);
  flex-shrink: 0;
}

.kpi-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.kpi-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;

  &.badge-success {
    color: #15803d;
    background: rgba(22, 163, 74, 0.1);
  }

  &.badge-warning {
    color: #b45309;
    background: rgba(217, 119, 6, 0.12);
  }

  &.badge-danger {
    color: #b91c1c;
    background: rgba(220, 38, 38, 0.1);
  }

  &.badge-neutral {
    color: var(--el-text-color-regular);
    background: var(--el-fill-color-light);
  }
}

.kpi-sub {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}

.kpi-bar {
  height: 3px;
  width: 100%;
  border-radius: 999px;
  background: var(--el-fill-color-light);
  overflow: hidden;
}

.kpi-bar-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.35s ease;

  &.fill-blue {
    background: #2563eb;
  }

  &.fill-teal {
    background: #0d9488;
  }

  &.fill-indigo {
    background: #4f46e5;
  }

  &.fill-amber {
    background: #d97706;
  }
}

.tabular-nums {
  font-variant-numeric: tabular-nums;
}

html.dark {
  .kpi-card {
    box-shadow: none;

    &.is-clickable:hover {
      box-shadow: none;
    }
  }

  .kpi-badge {
    &.badge-success {
      color: #4ade80;
    }
    &.badge-warning {
      color: #fbbf24;
    }
    &.badge-danger {
      color: #f87171;
    }
  }

  .kpi-icon {
    &.icon-blue {
      color: #60a5fa;
    }
    &.icon-teal {
      color: #2dd4bf;
    }
    &.icon-indigo {
      color: #818cf8;
    }
    &.icon-amber {
      color: #fbbf24;
    }
  }
}

@media (max-width: 1199px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 639px) {
  .kpi-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .kpi-value {
    font-size: 25px;
  }
}
</style>
