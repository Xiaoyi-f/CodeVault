<template>
  <div v-loading="loading" class="dashboard-page">
    <!-- 指标卡 -->
    <div class="metric-grid">
      <div class="metric-card">
        <div class="metric-value">{{ overview.totalCount }}</div>
        <div class="metric-label">片段总数</div>
      </div>
      <div class="metric-card">
        <div class="metric-value accent">{{ overview.dueCount }}</div>
        <div class="metric-label">待复习</div>
      </div>
      <div class="metric-card">
        <div class="metric-value">{{ overview.reviewedToday }}</div>
        <div class="metric-label">今日复习</div>
      </div>
      <div class="metric-card">
        <div class="metric-value">{{ overview.streakDays }}</div>
        <div class="metric-label">连续打卡 天</div>
      </div>
      <div class="metric-card">
        <div class="metric-value">{{ overview.masteredCount }}</div>
        <div class="metric-label">已熟练</div>
      </div>
      <div class="metric-card">
        <div class="metric-value">{{ overview.masteryAvg }}</div>
        <div class="metric-label">平均掌握度</div>
      </div>
    </div>

    <!-- 分布图 -->
    <div class="chart-row">
      <div class="chart-card">
        <div class="chart-title">语言分布</div>
        <div ref="langChartRef" class="chart-box" />
      </div>
      <div class="chart-card">
        <div class="chart-title">掌握度分布</div>
        <div ref="masteryChartRef" class="chart-box" />
      </div>
    </div>

    <!-- 学习曲线 -->
    <div class="chart-card trend-card">
      <div class="chart-title">
        学习曲线
        <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
        </el-radio-group>
      </div>
      <div ref="trendChartRef" class="chart-box trend-box" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, shallowRef } from "vue"
import * as echarts from "echarts/core"
import { BarChart, LineChart, PieChart } from "echarts/charts"
import { GridComponent, LegendComponent, TooltipComponent } from "echarts/components"
import { CanvasRenderer } from "echarts/renderers"
import type { ECharts } from "echarts/core"
import { getOverview, getTrend } from "@/api/stat"
import type { StatOverviewVO } from "@/types/index"

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const loading = ref(false)
const overview = ref<StatOverviewVO>({
  totalCount: 0,
  masteredCount: 0,
  dueCount: 0,
  reviewedToday: 0,
  streakDays: 0,
  masteryAvg: 0,
  langDist: [],
  masteryDist: []
})
const trendDays = ref(30)

// 图表实例放 shallowRef 避免深度代理
const langChartRef = ref<HTMLDivElement>()
const masteryChartRef = ref<HTMLDivElement>()
const trendChartRef = ref<HTMLDivElement>()
const langChart = shallowRef<ECharts>()
const masteryChart = shallowRef<ECharts>()
const trendChart = shallowRef<ECharts>()

const LANG_LABEL: Record<string, string> = {
  java: "Java",
  python: "Python",
  frontend: "Frontend"
}

function handleResize(): void {
  langChart.value?.resize()
  masteryChart.value?.resize()
  trendChart.value?.resize()
}

async function loadOverview(): Promise<void> {
  overview.value = await getOverview()
  renderLangChart()
  renderMasteryChart()
}

function renderLangChart(): void {
  if (!langChartRef.value) {
    return
  }
  langChart.value = echarts.init(langChartRef.value)
  const data = overview.value.langDist.map((item) => ({
    name: LANG_LABEL[item.name] || item.name,
    value: item.value
  }))
  langChart.value.setOption({
    tooltip: { trigger: "item" },
    legend: { bottom: 0 },
    series: [
      {
        type: "pie",
        radius: ["40%", "68%"],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 6, borderColor: "#fff", borderWidth: 2 },
        label: { show: true, formatter: "{b}\n{c}" },
        data
      }
    ]
  })
}

function renderMasteryChart(): void {
  if (!masteryChartRef.value) {
    return
  }
  masteryChart.value = echarts.init(masteryChartRef.value)
  masteryChart.value.setOption({
    tooltip: { trigger: "axis" },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: {
      type: "category",
      data: overview.value.masteryDist.map((item) => item.name)
    },
    yAxis: { type: "value", minInterval: 1 },
    series: [
      {
        type: "bar",
        name: "片段数",
        data: overview.value.masteryDist.map((item) => item.value),
        itemStyle: { color: "#409eff", borderRadius: [4, 4, 0, 0] }
      }
    ]
  })
}

async function loadTrend(): Promise<void> {
  const data = await getTrend(trendDays.value)
  if (!trendChartRef.value) {
    return
  }
  trendChart.value = echarts.init(trendChartRef.value)
  trendChart.value.setOption({
    tooltip: { trigger: "axis" },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: {
      type: "category",
      data: data.map((item) => item.day.slice(5)),
      boundaryGap: false
    },
    yAxis: { type: "value", minInterval: 1 },
    series: [
      {
        type: "line",
        name: "复习次数",
        data: data.map((item) => item.count),
        smooth: true,
        areaStyle: { opacity: 0.15 },
        itemStyle: { color: "#409eff" }
      }
    ]
  })
}

onMounted(async () => {
  loading.value = true
  try {
    await loadOverview()
    await loadTrend()
  } finally {
    loading.value = false
  }
  window.addEventListener("resize", handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize)
  langChart.value?.dispose()
  masteryChart.value?.dispose()
  trendChart.value?.dispose()
})
</script>

<style lang="scss" scoped>
.dashboard-page {
  // 固定一屏高度 图表自适应 消除外层滚动 116 = 顶栏 60 + 主区上下留白 56
  height: calc(100vh - 116px);
  display: flex;
  flex-direction: column;
  gap: 20px;
  overflow: hidden;
}

.metric-grid {
  flex-shrink: 0;
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 20px;
}

.metric-card {
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 12px;
  padding: 24px;
  text-align: center;

  .metric-value {
    font-size: 36px;
    font-weight: 700;
    color: var(--cv-text);

    &.accent {
      color: #f56c6c;
    }
  }

  .metric-label {
    margin-top: 6px;
    font-size: 15px;
    color: var(--cv-text-secondary);
  }
}

.chart-row {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.chart-card {
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 12px;
  padding: 20px;

  .chart-title {
    flex-shrink: 0;
    font-weight: 600;
    margin-bottom: 12px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .chart-box,
  .trend-box {
    flex: 1;
    min-height: 0;
  }
}

.trend-card {
  flex: 1;
  min-height: 0;
}

// 移动端恢复自然高度与固定图表高度 允许滚动
@media (max-width: 640px) {
  .dashboard-page {
    height: auto;
    gap: 12px;
    overflow: visible;
  }

  .metric-grid {
    grid-template-columns: repeat(3, 1fr);
    gap: 10px;
  }

  .metric-card {
    padding: 14px 8px;

    .metric-value {
      font-size: 22px;
    }

    .metric-label {
      font-size: 12px;
    }
  }

  .chart-row {
    grid-template-columns: 1fr;
  }

  .chart-card {
    .chart-box,
    .trend-box {
      flex: none;
    }

    .chart-box {
      height: 220px;
    }

    .trend-box {
      height: 260px;
    }
  }
}
</style>
