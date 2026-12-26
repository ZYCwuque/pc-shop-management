<template>
  <section class="chart-card" aria-label="业务结构分布">
    <div class="card-header">
      <div class="header-copy">
        <h2 class="card-title">{{ mode === 'order' ? '订单状态分布' : '商品分类占比' }}</h2>
        <p class="card-subtitle tabular-nums">
          {{ mode === 'order' ? `共统计 ${formatNumber(activeData.total)} 笔订单` : `覆盖 ${formatNumber(activeData.items.length)} 个在库品类` }}
        </p>
      </div>
      <el-segmented
        :model-value="mode"
        :options="modeOptions"
        size="small"
        @change="val => emit('update:mode', val)"
      />
    </div>

    <div class="chart-layout">
      <div v-if="hasData" ref="chartRef" class="donut-canvas" />
      <el-empty
        v-else
        :description="mode === 'order' ? '暂无订单状态数据' : '暂无商品分类统计'"
        :image-size="68"
        class="chart-empty"
      />

      <ul v-if="hasData" class="legend-list">
        <li v-for="item in legendItems" :key="item.key" class="legend-item">
          <span class="legend-left">
            <span class="legend-dot" :style="{ backgroundColor: item.color }" />
            <span class="legend-name">{{ item.name }}</span>
          </span>
          <span class="legend-right tabular-nums">
            <strong class="legend-value">{{ formatNumber(item.value) }}</strong>
            <span class="legend-percent">{{ item.percent }}%</span>
          </span>
        </li>
      </ul>
    </div>
  </section>
</template>

<script setup name="DistributionChartCard">
import { ref, computed, watch, onMounted, onActivated, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { formatNumber } from '../metrics'

const props = defineProps({
  mode: {
    type: String,
    default: 'order'
  },
  orderDistribution: {
    type: Object,
    required: true
  },
  categoryDistribution: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['update:mode'])

const modeOptions = [
  { label: '订单状态', value: 'order' },
  { label: '商品分类', value: 'category' }
]

const chartRef = ref(null)
const isDark = ref(false)
let chartInstance = null
let resizeObserver = null
let themeObserver = null

const activeData = computed(() => {
  return props.mode === 'category' ? props.categoryDistribution : props.orderDistribution
})

const hasData = computed(() => {
  return Array.isArray(activeData.value?.items) && activeData.value.items.length > 0 && activeData.value.total > 0
})

const legendItems = computed(() => {
  return (activeData.value?.items || []).slice(0, 6)
})

function detectDarkMode() {
  if (typeof document === 'undefined') return false
  return document.documentElement.classList.contains('dark')
}

function buildOption() {
  const data = activeData.value || { total: 0, items: [] }
  const items = data.items || []
  const textColor = isDark.value ? '#e2e8f0' : '#1e293b'
  const subColor = isDark.value ? '#94a3b8' : '#64748b'
  const borderColor = isDark.value ? '#1d1e1f' : '#ffffff'
  const tooltipBg = isDark.value ? '#1e293b' : '#ffffff'
  const tooltipBorder = isDark.value ? '#334155' : '#e2e8f0'

  return {
    animationDuration: 420,
    tooltip: {
      trigger: 'item',
      backgroundColor: tooltipBg,
      borderColor: tooltipBorder,
      borderWidth: 1,
      textStyle: {
        color: textColor,
        fontSize: 12.5
      },
      formatter(params) {
        const unit = props.mode === 'order' ? '单' : '件'
        return `<div style="display:flex;align-items:center;gap:6px;">
          ${params.marker}
          <span>${params.name}</span>
        </div>
        <div style="margin-top:4px;font-variant-numeric:tabular-nums;">
          <strong>${formatNumber(params.value)}</strong> ${unit}（${params.percent}%）
        </div>`
      }
    },
    title: {
      text: formatNumber(data.total),
      subtext: props.mode === 'order' ? '订单总数' : '商品SKU',
      left: 'center',
      top: '39%',
      itemGap: 4,
      textStyle: {
        fontSize: 24,
        fontWeight: 700,
        color: textColor
      },
      subtextStyle: {
        fontSize: 12,
        color: subColor
      }
    },
    series: [
      {
        name: props.mode === 'order' ? '订单状态' : '商品分类',
        type: 'pie',
        radius: ['58%', '82%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: true,
        label: { show: false },
        labelLine: { show: false },
        itemStyle: {
          borderColor,
          borderWidth: 2,
          borderRadius: 4
        },
        emphasis: {
          scale: true,
          scaleSize: 5
        },
        data: items.map(item => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: item.color }
        }))
      }
    ]
  }
}

function handleResize() {
  if (chartInstance && !chartInstance.isDisposed()) {
    chartInstance.resize()
  }
}

function initOrUpdateChart() {
  if (!hasData.value || !chartRef.value) {
    disposeChart()
    return
  }
  if (!chartInstance || chartInstance.isDisposed()) {
    chartInstance = echarts.init(chartRef.value)
  }
  chartInstance.setOption(buildOption(), true)
}

function disposeChart() {
  if (chartInstance) {
    if (!chartInstance.isDisposed()) {
      chartInstance.dispose()
    }
    chartInstance = null
  }
}

watch(
  () => [props.mode, props.orderDistribution, props.categoryDistribution, isDark.value],
  async () => {
    await nextTick()
    initOrUpdateChart()
    if (resizeObserver && chartRef.value) {
      resizeObserver.disconnect()
      resizeObserver.observe(chartRef.value)
    }
  },
  { deep: true }
)

onMounted(async () => {
  isDark.value = detectDarkMode()
  await nextTick()
  initOrUpdateChart()

  window.addEventListener('resize', handleResize)

  if (typeof ResizeObserver !== 'undefined' && chartRef.value) {
    resizeObserver = new ResizeObserver(() => {
      handleResize()
    })
    resizeObserver.observe(chartRef.value)
  }

  if (typeof MutationObserver !== 'undefined') {
    themeObserver = new MutationObserver(() => {
      const next = detectDarkMode()
      if (next !== isDark.value) {
        isDark.value = next
      }
    })
    themeObserver.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ['class']
    })
  }
})

onActivated(() => {
  nextTick(() => handleResize())
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (themeObserver) {
    themeObserver.disconnect()
    themeObserver = null
  }
  disposeChart()
})
</script>

<style scoped lang="scss">
.chart-card {
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 18px 20px 14px;
  height: 100%;
  display: flex;
  flex-direction: column;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.header-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.card-subtitle {
  margin: 0;
  font-size: 12.5px;
  color: var(--el-text-color-secondary);
}

.chart-layout {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
}

.donut-canvas {
  width: 100%;
  height: 205px;
}

.chart-empty {
  padding: 24px 0;
}

.legend-list {
  list-style: none;
  margin: 0;
  padding: 8px 0 0;
  border-top: 1px dashed var(--el-border-color-lighter);
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 14px;
}

.legend-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12.5px;
  min-width: 0;
}

.legend-left {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.legend-name {
  color: var(--el-text-color-regular);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.legend-right {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.legend-value {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.legend-percent {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  min-width: 36px;
  text-align: right;
}

.tabular-nums {
  font-variant-numeric: tabular-nums;
}

html.dark .chart-card {
  box-shadow: none;
}

@media (max-width: 479px) {
  .legend-list {
    grid-template-columns: 1fr;
  }
}
</style>
