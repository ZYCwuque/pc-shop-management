<template>
  <header class="cockpit-header">
    <div class="header-main">
      <div class="brand-block">
        <div class="brand-icon" aria-hidden="true">
          <el-icon :size="22"><Monitor /></el-icon>
        </div>
        <div class="brand-copy">
          <div class="title-row">
            <h1 class="cockpit-title">电脑店运营驾驶舱</h1>
            <span
              class="status-pill"
              :class="isLive ? 'is-live' : 'is-demo'"
              :title="isLive ? '已连接后端业务接口' : '当前显示演示样例数据'"
            >
              <span class="status-dot" />
              {{ statusBadgeText }}
            </span>
            <span v-if="scopeLabel" class="scope-chip">{{ scopeLabel }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-item">
              <el-icon :size="13"><Calendar /></el-icon>
              {{ todayLabel }}
            </span>
            <span class="meta-sep" aria-hidden="true">·</span>
            <span class="meta-item tabular-nums">
              <el-icon :size="13"><Clock /></el-icon>
              最近同步：{{ updatedLabel }}
            </span>
          </div>
        </div>
      </div>

      <div class="header-actions">
        <div class="mode-control">
          <el-segmented
            :model-value="viewMode"
            :options="modeOptions"
            size="default"
            @change="val => emit('change-mode', val)"
          />
          <el-button
            :icon="Refresh"
            :loading="loading"
            circle
            class="refresh-btn"
            :title="isLive ? '刷新实时数据' : '重试连接并刷新'"
            @click="emit('refresh')"
          />
        </div>

        <div class="nav-divider" aria-hidden="true" />

        <nav class="quick-nav" aria-label="业务模块快捷入口">
          <el-button
            v-for="item in quickNavItems"
            :key="item.key"
            :type="item.type"
            :plain="item.type === 'default'"
            :icon="iconMap[item.icon]"
            size="default"
            class="nav-btn"
            @click="emit('navigate', item)"
          >
            {{ item.label }}
          </el-button>
        </nav>
      </div>
    </div>

    <div
      v-if="notice"
      class="header-notice"
      :class="isLive ? 'notice-info' : 'notice-demo'"
      role="status"
    >
      <div class="notice-content">
        <el-icon :size="15" class="notice-icon">
          <InfoFilled />
        </el-icon>
        <span>
          <strong>{{ isLive ? '数据范围提示：' : '演示样例数据：' }}</strong>
          {{ notice }}
        </span>
      </div>
      <el-button
        v-if="!isLive"
        link
        type="primary"
        size="small"
        :loading="loading"
        @click="emit('retry-live')"
      >
        {{ isFallback ? '重试实时连接' : '切回实时数据' }}
      </el-button>
    </div>
  </header>
</template>

<script setup name="CockpitHeader">
import { computed } from 'vue'
import {
  Monitor,
  Calendar,
  Clock,
  Refresh,
  InfoFilled,
  Goods,
  List,
  Service,
  Shop
} from '@element-plus/icons-vue'
import { QUICK_NAV_ITEMS } from '../constants'

const props = defineProps({
  isLive: {
    type: Boolean,
    default: false
  },
  isFallback: {
    type: Boolean,
    default: false
  },
  viewMode: {
    type: String,
    default: 'demo'
  },
  scopeLabel: {
    type: String,
    default: ''
  },
  notice: {
    type: String,
    default: ''
  },
  updatedAt: {
    type: [Date, String, Number],
    default: null
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['change-mode', 'refresh', 'retry-live', 'navigate'])

const iconMap = {
  Goods,
  List,
  Service,
  Shop
}

const quickNavItems = QUICK_NAV_ITEMS

const modeOptions = [
  { label: '实时数据', value: 'live' },
  { label: '演示视图', value: 'demo' }
]

const statusBadgeText = computed(() => {
  if (props.isLive) return '在线 · 实时数据'
  return props.isFallback ? '离线演示降级' : '演示样例数据'
})

const todayLabel = computed(() => {
  const now = new Date()
  const weekNames = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const y = now.getFullYear()
  const m = String(now.getMonth() + 1).padStart(2, '0')
  const d = String(now.getDate()).padStart(2, '0')
  return `${y}年${m}月${d}日 ${weekNames[now.getDay()]}`
})

const updatedLabel = computed(() => {
  if (!props.updatedAt) return '--:--:--'
  const dt = props.updatedAt instanceof Date ? props.updatedAt : new Date(props.updatedAt)
  if (Number.isNaN(dt.getTime())) return '--:--:--'
  const hh = String(dt.getHours()).padStart(2, '0')
  const mm = String(dt.getMinutes()).padStart(2, '0')
  const ss = String(dt.getSeconds()).padStart(2, '0')
  return `${hh}:${mm}:${ss}`
})
</script>

<style scoped lang="scss">
.cockpit-header {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 18px 20px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.header-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.brand-block {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 260px;
}

.brand-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #2563eb;
  background: rgba(37, 99, 235, 0.08);
  border: 1px solid rgba(37, 99, 235, 0.16);
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.cockpit-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: -0.01em;
  color: var(--el-text-color-primary);
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;

  .status-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    flex-shrink: 0;
  }

  &.is-live {
    color: #15803d;
    background: rgba(22, 163, 74, 0.1);
    border: 1px solid rgba(22, 163, 74, 0.22);

    .status-dot {
      background: #16a34a;
      box-shadow: 0 0 0 3px rgba(22, 163, 74, 0.18);
    }
  }

  &.is-demo {
    color: #b45309;
    background: rgba(217, 119, 6, 0.1);
    border: 1px solid rgba(217, 119, 6, 0.24);

    .status-dot {
      background: #d97706;
    }
  }
}

.scope-chip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-light);
  padding: 2px 8px;
  border-radius: 6px;
  white-space: nowrap;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12.5px;
  color: var(--el-text-color-secondary);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.meta-sep {
  opacity: 0.5;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.mode-control {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.refresh-btn {
  flex-shrink: 0;
}

.nav-divider {
  width: 1px;
  height: 22px;
  background: var(--el-border-color-lighter);
}

.quick-nav {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;

  :deep(.el-button + .el-button) {
    margin-left: 0;
  }
}

.header-notice {
  margin-top: 14px;
  padding: 9px 12px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12.5px;
  line-height: 1.5;

  &.notice-demo {
    color: var(--el-text-color-regular);
    background: rgba(217, 119, 6, 0.07);
    border: 1px solid rgba(217, 119, 6, 0.2);

    .notice-icon {
      color: #d97706;
    }
  }

  &.notice-info {
    color: var(--el-text-color-regular);
    background: rgba(37, 99, 235, 0.06);
    border: 1px solid rgba(37, 99, 235, 0.16);

    .notice-icon {
      color: #2563eb;
    }
  }
}

.notice-content {
  display: flex;
  align-items: center;
  gap: 7px;
  flex: 1;
  min-width: 220px;

  strong {
    color: var(--el-text-color-primary);
    font-weight: 600;
  }
}

.tabular-nums {
  font-variant-numeric: tabular-nums;
}

html.dark {
  .cockpit-header {
    box-shadow: none;
  }

  .brand-icon {
    color: #60a5fa;
    background: rgba(59, 130, 246, 0.14);
    border-color: rgba(59, 130, 246, 0.28);
  }

  .status-pill {
    &.is-live {
      color: #4ade80;
    }
    &.is-demo {
      color: #fbbf24;
    }
  }
}

@media (max-width: 1199px) {
  .nav-divider {
    display: none;
  }
}

@media (max-width: 767px) {
  .cockpit-header {
    padding: 14px;
  }

  .cockpit-title {
    font-size: 18px;
  }

  .header-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }

  .mode-control {
    justify-content: space-between;
  }

  .quick-nav {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .nav-btn {
    width: 100%;
  }
}
</style>
