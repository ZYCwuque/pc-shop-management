<template>
  <div class="app-container cockpit-page">
    <CockpitHeader
      :is-live="isLive"
      :is-fallback="isFallback"
      :view-mode="activeViewMode"
      :scope-label="scopeLabel"
      :notice="notice"
      :updated-at="updatedAt"
      :loading="loading"
      @change-mode="handleModeChange"
      @refresh="handleRefresh"
      @retry-live="handleRetryLive"
      @navigate="handleNavigate"
    />

    <div v-if="initializing" class="skeleton-shell" aria-busy="true">
      <div class="skeleton-kpis">
        <div v-for="n in 4" :key="n" class="skeleton-card">
          <el-skeleton :rows="2" animated />
        </div>
      </div>
      <div class="skeleton-charts">
        <div class="skeleton-card skeleton-tall">
          <el-skeleton :rows="6" animated />
        </div>
        <div class="skeleton-card skeleton-tall">
          <el-skeleton :rows="6" animated />
        </div>
      </div>
    </div>

    <template v-else>
      <KpiCards
        :kpis="snapshot.kpis"
        :loading="loading"
        @navigate="handleNavigate"
      />

      <el-row :gutter="16" class="charts-row">
        <el-col :xs="24" :sm="24" :md="24" :lg="15" :xl="15" class="chart-col">
          <TrendChartCard
            v-model:range-days="trendDays"
            :series="activeTrendSeries"
          />
        </el-col>
        <el-col :xs="24" :sm="24" :md="24" :lg="9" :xl="9" class="chart-col">
          <DistributionChartCard
            v-model:mode="distributionMode"
            :order-distribution="snapshot.orderDistribution"
            :category-distribution="snapshot.categoryDistribution"
          />
        </el-col>
      </el-row>

      <TodoOperations
        :todos="snapshot.todos"
        @navigate="handleNavigate"
      />
    </template>

    <footer class="cockpit-footer">
      <span>电脑店管理系统 · 门店运营驾驶舱</span>
      <span class="footer-sep" aria-hidden="true">·</span>
      <span>支持实时业务汇总与离线演示自动降级</span>
    </footer>
  </div>
</template>

<script setup name="Index">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import useUserStore from '@/store/modules/user'
import CockpitHeader from './dashboard/components/CockpitHeader.vue'
import KpiCards from './dashboard/components/KpiCards.vue'
import TrendChartCard from './dashboard/components/TrendChartCard.vue'
import DistributionChartCard from './dashboard/components/DistributionChartCard.vue'
import TodoOperations from './dashboard/components/TodoOperations.vue'
import { loadCockpitData } from './dashboard/dataService'
import { buildCockpitSnapshot } from './dashboard/metrics'

const router = useRouter()
const userStore = useUserStore()

const initializing = ref(true)
const loading = ref(false)
const isLive = ref(false)
const isFallback = ref(false)
const scopeLabel = ref('')
const notice = ref('')
const updatedAt = ref(null)
const snapshot = ref(buildCockpitSnapshot({}))

const trendDays = ref(7)
const distributionMode = ref('order')

let requestSeq = 0

const activeViewMode = computed(() => (isLive.value ? 'live' : 'demo'))

const activeTrendSeries = computed(() => {
  return trendDays.value === 14 ? snapshot.value.trend14 : snapshot.value.trend7
})

async function fetchDashboard(preferMode = 'auto') {
  const seq = ++requestSeq
  loading.value = true
  try {
    const result = await loadCockpitData({
      preferMode,
      roles: userStore?.roles || []
    })
    if (seq !== requestSeq) return

    snapshot.value = result.snapshot
    isLive.value = result.isLive
    isFallback.value = result.isFallback
    scopeLabel.value = result.scopeLabel
    notice.value = result.notice
    updatedAt.value = result.updatedAt

    if (preferMode === 'live' && result.isFallback) {
      ElMessage.warning('暂未连接上实时后端，已保持演示样例数据视图')
    }
  } catch (err) {
    if (seq !== requestSeq) return
    console.warn('[Cockpit] 加载异常，已降级为演示视图:', err)
    const fallback = await loadCockpitData({ preferMode: 'demo' })
    snapshot.value = fallback.snapshot
    isLive.value = false
    isFallback.value = true
    scopeLabel.value = fallback.scopeLabel
    notice.value = '数据加载发生异常，已自动降级为演示样例数据'
    updatedAt.value = fallback.updatedAt
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      initializing.value = false
    }
  }
}

function handleModeChange(nextMode) {
  if (nextMode === 'demo') {
    fetchDashboard('demo')
    return
  }
  if (nextMode === 'live') {
    fetchDashboard('live')
  }
}

function handleRefresh() {
  fetchDashboard(isLive.value ? 'live' : 'auto')
}

function handleRetryLive() {
  fetchDashboard('live')
}

function handleNavigate(target) {
  const path = typeof target === 'string' ? target : target?.path
  const label = typeof target === 'object' ? (target?.label || path) : path
  if (!path) return

  const resolved = router.resolve(path)
  const isNotFound = resolved.matched.length === 0 ||
    resolved.matched.some(record => record.path.includes(':pathMatch'))

  if (isNotFound) {
    ElMessage.warning(`当前账号暂未分配「${label}」菜单权限，请使用对应角色登录或联系管理员开通`)
    return
  }

  router.push(path)
}

onMounted(() => {
  fetchDashboard('auto')
})
</script>

<style scoped lang="scss">
.cockpit-page {
  min-height: calc(100vh - 84px);
  padding: 18px 20px 24px;
  background: var(--el-fill-color-lighter);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.charts-row {
  row-gap: 16px;
}

.chart-col {
  display: flex;
  flex-direction: column;
}

.skeleton-shell {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-kpis {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.skeleton-charts {
  display: grid;
  grid-template-columns: 15fr 9fr;
  gap: 16px;
}

.skeleton-card {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 20px;
}

.skeleton-tall {
  min-height: 320px;
}

.cockpit-footer {
  margin-top: auto;
  padding-top: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.footer-sep {
  opacity: 0.45;
}

html.dark .cockpit-page {
  background: var(--el-bg-color);
}

@media (max-width: 1199px) {
  .skeleton-kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .skeleton-charts {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 767px) {
  .cockpit-page {
    padding: 12px 12px 20px;
    gap: 12px;
  }

  .skeleton-kpis {
    grid-template-columns: 1fr;
  }
}
</style>
