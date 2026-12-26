<template>
  <section class="chart-card" aria-label="订单量与销售额趋势">
    <div class="card-header">
      <div class="header-copy">
        <h2 class="card-title">销售与订单趋势</h2>
        <p class="card-subtitle tabular-nums">
          周期累计 <strong>{{ formatNumber(series.totalPeriodOrders) }}</strong> 单 · 有效成交额
          <strong>{{ formatCurrency(series.totalPeriodSales, { decimals: 0 }) }}</strong>
        </p>
      </div>
      <el-segmented
        :model-value="rangeDays"
        :options="rangeOptions"
        size="small"
        @change="val => emit('update:rangeDays', val)"
      />
    </div>

    <div class="chart-body">
      <div v-if="hasAnyData" ref="chartRef" class="chart-canvas" />
      <el-empty
        v-else
        description="当前周期暂无订单趋势记录"
        :image-size="72"
        class="chart-empty"
      />
    </div>

    <div class="card-footnote">
      注：柱状代表当日创建订单量（含取消/退货），折线代表有效销售额（已剔除已取消与已退货订单）。
    </div>
  </section>
</template>

<script setup name="TrendChartCard">
import { ref, computed, watch, onMounted, onActivated, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { formatCurrency, formatNumber } from '../metrics'

const props = defineProps({
  series: {
    type: Object,
    required: true
  },
  rangeDays: {
    type: Number,
    default: 7
  }
})

const emit = defineEmits(['update:rangeDays'])

const rangeOptions = [
  { label: '近 7 天', value: 7 },
  { label: '近 14 天', value: 14 }
]

const chartRef = ref(null)
const isDark = ref(false)
let chartInstance = null
let resizeObserver = null
let themeObserver = null

const hasAnyData = computed(() => {
  const labels = props.series?.labels || []
  return labels.length > 0
})

function detectDarkMode() {
  if (typeof document === 'undefined') return false
  return document.documentElement.classList.contains('dark')
}

function getThemeColors() {
  if (isDark.value) {
    return {
      text: '#94a3b8',
      title: '#e2e8f0',
      splitLine: 'rgba(148, 163, 184, 0.14)',
      axisLine: 'rgba(148, 163, 184, 0.22)',
      tooltipBg: '#1e293b',
      tooltipBorder: '#334155',
      barColor: '#3b82f6',
      barHover: '#60a5fa',
      lineColor: '#2dd4bf'
    }
  }
  return {
    text: '#64748b',
    title: '#1e293b',
    splitLine: '#e2e8f0',
    axisLine: '#cbd5e1',
    tooltipBg: '#ffffff',
    tooltipBorder: '#e2e8f0',
    barColor: '#2563eb',
    barHover: '#1d4ed8',
    lineColor: '#0d9488'
  }
}

function buildOption() {
  const s = props.series || {}
  const labels = s.labels || []
  const dateKeys = s.dateKeys || []
  const orderCounts = s.orderCounts || []
  const salesAmounts = s.salesAmounts || []
  const colors = getThemeColors()

  return {
    animationDuration: 450,
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow',
        shadowStyle: {
          color: isDark.value ? 'rgba(59, 130, 246, 0.08)' : 'rgba(37, 99, 235, 0.05)'
        }
      },
      backgroundColor: colors.tooltipBg,
      borderColor: colors.tooltipBorder,
      borderWidth: 1,
      textStyle: {
        color: colors.title,
        fontSize: 12.5
      },
      formatter(params) {
        if (!Array.isArray(params) || params.length === 0) return ''
        const idx = params[0].dataIndex
        const fullDate = dateKeys[idx] || params[0].axisValue
        const lines = params.map(item => {
          const valText = item.seriesName === '销售额'
            ? formatCurrency(item.value, { decimals: 0 })
            : `${formatNumber(item.value)} 单`
          return `<div style="display:flex;align-items:center;justify-content:space-between;gap:18px;margin-top:4px;">
            <span style="display:inline-flex;align-items:center;gap:6px;color:${colors.text};">${item.marker}${item.seriesName}</span>
            <strong style="font-variant-numeric:tabular-nums;color:${colors.title};">${valText}</strong>
          </div>`
        })
        return `<div style="font-weight:600;margin-bottom:4px;font-variant-numeric:tabular-nums;">${fullDate}</div>${lines.join('')}`
      }
    },
    legend: {
      top: 0,
      right: 4,
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 16,
      textStyle: {
        color: colors.text,
        fontSize: 12
      }
    },
    grid: {
      top: 38,
      left: 12,
      right: 12,
      bottom: 8,
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: colors.axisLine } },
      axisTick: { show: false },
      axisLabel: {
        color: colors.text,
        fontSize: 11.5,
        margin: 10
      }
    },
    yAxis: [
      {
        type: 'value',
        name: '订单 (单)',
        minInterval: 1,
        nameTextStyle: {
          color: colors.text,
          fontSize: 11,
          padding: [0, 0, 2, 0]
        },
        axisLabel: {
          color: colors.text,
          fontSize: 11
        },
        splitLine: {
          lineStyle: {
            color: colors.splitLine,
            type: 'dashed'
          }
        }
      },
      {
        type: 'value',
        name: '金额 (元)',
        nameTextStyle: {
          color: colors.text,
          fontSize: 11,
          padding: [0, 0, 2, 0]
        },
        axisLabel: {
          color: colors.text,
          fontSize: 11,
          formatter(value) {
            if (value >= 10000) return `${(value / 10000).toFixed(value % 10000 === 0 ? 0 : 1)}w`
            if (value >= 1000) return `${(value / 1000).toFixed(value % 1000 === 0 ? 0 : 1)}k`
            return String(value)
          }
        },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '订单量',
        type: 'bar',
        yAxisIndex: 0,
        barMaxWidth: props.rangeDays === 14 ? 16 : 26,
        data: orderCounts,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: colors.barColor },
            { offset: 1, color: isDark.value ? 'rgba(59, 130, 246, 0.35)' : 'rgba(37, 99, 235, 0.45)' }
          ]),
          borderRadius: [5, 5, 0, 0]
        },
        emphasis: {
          itemStyle: { color: colors.barHover }
        }
      },
      {
        name: '销售额',
        type: 'line',
        yAxisIndex: 1,
        smooth: 0.32,
        symbol: 'circle',
        symbolSize: 7,
        data: salesAmounts,
        itemStyle: {
          color: colors.lineColor,
          borderColor: colors.tooltipBg,
          borderWidth: 2
        },
        lineStyle: {
          width: 2.5,
          color: colors.lineColor
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: isDark.value ? 'rgba(45, 212, 191, 0.22)' : 'rgba(13, 148, 136, 0.16)' },
            { offset: 1, color: 'rgba(13, 148, 136, 0.01)' }
          ])
        }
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
  if (!hasAnyData.value || !chartRef.value) {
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
  () => [props.series, props.rangeDays, isDark.value],
  async () => {
    await nextTick()
    initOrUpdateChart()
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
  margin-bottom: 10px;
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

  strong {
    color: var(--el-text-color-primary);
    font-weight: 600;
  }
}

.chart-body {
  position: relative;
  flex: 1;
  min-height: 290px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chart-canvas {
  width: 100%;
  height: 290px;
}

.chart-empty {
  padding: 24px 0;
}

.card-footnote {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--el-border-color-lighter);
  font-size: 11.5px;
  color: var(--el-text-color-secondary);
  line-height: 1.45;
}

.tabular-nums {
  font-variant-numeric: tabular-nums;
}

html.dark .chart-card {
  box-shadow: none;
}
</style>
