<template>
  <section class="todo-grid" aria-label="待办运营提醒">
    <!-- 左栏：待处理 / 待发货订单 -->
    <article class="panel-card">
      <div class="panel-header">
        <div class="panel-title-group">
          <h2 class="panel-title">待发货订单提醒</h2>
          <el-tag
            size="small"
            :type="todos.pendingOrdersTotal > 0 ? 'warning' : 'success'"
            effect="light"
            round
            class="tabular-nums"
          >
            {{ todos.pendingOrdersTotal }} 单
          </el-tag>
        </div>
        <el-button
          link
          type="primary"
          size="small"
          @click="emit('navigate', { path: '/manage/orders', label: '订单管理' })"
        >
          进入订单管理
          <el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
      </div>

      <div v-if="todos.pendingOrders.length > 0" class="order-list">
        <div
          v-for="order in todos.pendingOrders"
          :key="order.id ?? order.orderNumber"
          class="order-row"
        >
          <div class="order-primary">
            <div class="order-head">
              <span class="order-no tabular-nums">{{ order.orderNumber }}</span>
              <el-tag
                size="small"
                :type="getOrderStatusMeta(order.status).tagType"
                effect="plain"
              >
                {{ getOrderStatusMeta(order.status).label }}
              </el-tag>
            </div>
            <div class="order-desc">
              <span class="product-text">{{ order.productText }}</span>
              <span v-if="order.userName" class="meta-dot">· {{ order.userName }}</span>
            </div>
          </div>

          <div class="order-meta">
            <div class="order-amount tabular-nums">{{ formatCurrency(order.amount, { decimals: 0 }) }}</div>
            <div class="order-time tabular-nums">{{ formatDateTimeCompact(order.createTime) }}</div>
          </div>

          <el-button
            link
            type="primary"
            size="small"
            class="row-action"
            @click="emit('navigate', { path: '/manage/orders', label: '订单管理' })"
          >
            去处理
          </el-button>
        </div>
      </div>

      <el-empty
        v-else
        description="当前暂无待发货订单，履约状态良好"
        :image-size="76"
        class="panel-empty"
      />

      <div class="panel-footer tabular-nums">
        <span>展示最新 {{ todos.pendingOrders.length }} 条待发货单，共 {{ todos.pendingOrdersTotal }} 条待处理</span>
      </div>
    </article>

    <!-- 右栏：低库存预警 + 最新售后待办 -->
    <div class="right-stack">
      <article class="panel-card compact-card">
        <div class="panel-header">
          <div class="panel-title-group">
            <h2 class="panel-title">低库存商品预警</h2>
            <el-tag
              size="small"
              :type="todos.lowStockTotal > 0 ? 'danger' : 'success'"
              effect="light"
              round
              class="tabular-nums"
            >
              {{ todos.lowStockTotal }} 件
            </el-tag>
          </div>
          <el-button
            link
            type="primary"
            size="small"
            @click="emit('navigate', { path: '/manage/products', label: '商品管理' })"
          >
            去补货
            <el-icon class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div v-if="todos.lowStockItems.length > 0" class="stock-list">
          <div
            v-for="item in todos.lowStockItems"
            :key="item.id ?? item.productName"
            class="stock-row"
          >
            <div class="stock-info">
              <div class="stock-name">{{ item.productName }}</div>
              <div class="stock-sub">
                <span>{{ item.categoryLabel }}</span>
                <span v-if="item.brand">· {{ item.brand }}</span>
              </div>
            </div>
            <div class="stock-meter">
              <el-progress
                :percentage="Math.min(100, Math.round((item.stock / Math.max(lowStockThreshold, 1)) * 100))"
                :status="item.severity === 'out' || item.severity === 'critical' ? 'exception' : 'warning'"
                :show-text="false"
                :stroke-width="6"
              />
            </div>
            <el-tag
              size="small"
              :type="item.severity === 'out' ? 'danger' : 'warning'"
              effect="light"
              class="stock-badge tabular-nums"
            >
              {{ item.stock === 0 ? '已缺货' : `剩 ${item.stock} 件` }}
            </el-tag>
          </div>
        </div>

        <el-empty
          v-else
          description="所有在售商品库存均高于预警线"
          :image-size="56"
          class="panel-empty compact-empty"
        />
      </article>

      <article class="panel-card compact-card">
        <div class="panel-header">
          <div class="panel-title-group">
            <h2 class="panel-title">最新售后待办</h2>
            <el-tag
              size="small"
              :type="todos.pendingAftersalesTotal > 0 ? 'warning' : 'success'"
              effect="light"
              round
              class="tabular-nums"
            >
              {{ todos.pendingAftersalesTotal }} 单
            </el-tag>
          </div>
          <el-button
            link
            type="primary"
            size="small"
            @click="emit('navigate', { path: '/manage/aftersales', label: '售后管理' })"
          >
            进入售后管理
            <el-icon class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
        </div>

        <div v-if="todos.pendingAftersales.length > 0" class="aftersales-list">
          <div
            v-for="item in todos.pendingAftersales"
            :key="item.id ?? item.orderNumber"
            class="aftersales-row"
          >
            <div class="aftersales-main">
              <div class="aftersales-head">
                <el-tag
                  size="small"
                  :type="getServiceTypeMeta(item.serviceType).tagType"
                  effect="plain"
                >
                  {{ getServiceTypeMeta(item.serviceType).label }}
                </el-tag>
                <span class="aftersales-no tabular-nums">{{ item.orderNumber }}</span>
                <span class="aftersales-user">{{ item.userName }}</span>
              </div>
              <p class="aftersales-desc">{{ item.problemDescription }}</p>
            </div>
            <div class="aftersales-right">
              <el-tag
                size="small"
                :type="getAfterSalesStatusMeta(item.serviceStatus).tagType"
                effect="light"
              >
                {{ getAfterSalesStatusMeta(item.serviceStatus).label }}
              </el-tag>
              <span class="aftersales-date tabular-nums">
                {{ item.scheduledDate || formatDateTimeCompact(item.createTime) }}
              </span>
            </div>
          </div>
        </div>

        <el-empty
          v-else
          description="当前无待处理售后工单"
          :image-size="56"
          class="panel-empty compact-empty"
        />
      </article>
    </div>
  </section>
</template>

<script setup name="TodoOperations">
import { ArrowRight } from '@element-plus/icons-vue'
import {
  LOW_STOCK_THRESHOLD,
  getOrderStatusMeta,
  getAfterSalesStatusMeta,
  getServiceTypeMeta
} from '../constants'
import { formatCurrency, formatDateTimeCompact } from '../metrics'

defineProps({
  todos: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['navigate'])

const lowStockThreshold = LOW_STOCK_THRESHOLD
</script>

<style scoped lang="scss">
.todo-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  align-items: stretch;
}

.right-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.panel-card {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  min-width: 0;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.compact-card {
  flex: 1;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.panel-title-group {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.panel-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  white-space: nowrap;
}

.order-list {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.order-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 14px;
  padding: 11px 8px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  border-radius: 8px;
  transition: background-color 0.15s ease;

  &:hover {
    background: var(--el-fill-color-lighter);
  }

  &:last-child {
    border-bottom: none;
  }
}

.order-primary {
  min-width: 0;
}

.order-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.order-no {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.order-desc {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta-dot {
  margin-left: 4px;
}

.order-meta {
  text-align: right;
  white-space: nowrap;
}

.order-amount {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.order-time {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--el-text-color-secondary);
}

.row-action {
  padding: 4px 6px;
}

.stock-list,
.aftersales-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stock-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 82px 76px;
  align-items: center;
  gap: 12px;
  padding: 9px 6px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  border-radius: 7px;

  &:hover {
    background: var(--el-fill-color-lighter);
  }

  &:last-child {
    border-bottom: none;
  }
}

.stock-info {
  min-width: 0;
}

.stock-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stock-sub {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--el-text-color-secondary);
}

.stock-badge {
  justify-self: end;
}

.aftersales-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 9px 6px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  border-radius: 7px;

  &:hover {
    background: var(--el-fill-color-lighter);
  }

  &:last-child {
    border-bottom: none;
  }
}

.aftersales-main {
  flex: 1;
  min-width: 0;
}

.aftersales-head {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.aftersales-no {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.aftersales-user {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.aftersales-desc {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.45;
  color: var(--el-text-color-regular);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.aftersales-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  flex-shrink: 0;
}

.aftersales-date {
  font-size: 11.5px;
  color: var(--el-text-color-secondary);
}

.panel-empty {
  flex: 1;
  padding: 20px 0;
}

.compact-empty {
  padding: 10px 0;
}

.panel-footer {
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px dashed var(--el-border-color-lighter);
  font-size: 11.5px;
  color: var(--el-text-color-secondary);
}

.tabular-nums {
  font-variant-numeric: tabular-nums;
}

html.dark .panel-card {
  box-shadow: none;
}

@media (max-width: 1199px) {
  .todo-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 639px) {
  .panel-card {
    padding: 14px;
  }

  .order-row {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 8px;
  }

  .row-action {
    display: none;
  }

  .stock-row {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .stock-meter {
    display: none;
  }
}
</style>
