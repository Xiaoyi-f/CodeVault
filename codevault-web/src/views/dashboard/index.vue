<template>
  <!-- 只有概览确认当前账号没有片段时才显示创建引导 -->
  <section v-if="overview?.totalCount === 0" class="dashboard-message" aria-labelledby="empty-title">
    <!-- 代码窗口与登录页同款的新芽小助手 -->
    <svg class="empty-art" viewBox="0 0 240 156" fill="none" aria-hidden="true">
      <defs>
        <linearGradient id="dashboard-mint" x1="0" y1="0" x2=".4" y2="1">
          <stop stop-color="#75efd1" />
          <stop offset="1" stop-color="#00b99b" />
        </linearGradient>
      </defs>
      <ellipse cx="120" cy="139" rx="96" ry="8" fill="#d6f5ea" />
      <g stroke="#9bdcc8" stroke-width="2">
        <rect x="32" y="18" width="154" height="114" rx="15" fill="#e1f9f0" />
        <path d="M32 46h154v71a15 15 0 0 1-15 15H47a15 15 0 0 1-15-15Z" fill="white" />
      </g>
      <circle cx="48" cy="32" r="3.5" fill="#21bc95" />
      <circle cx="60" cy="32" r="3.5" fill="#88dcca" />
      <circle cx="72" cy="32" r="3.5" fill="#ffbf59" />
      <g stroke-linecap="round" stroke-linejoin="round" stroke-width="5">
        <path d="m65 79-11 10 11 10m30-20 11 10-11 10M85 72l-10 34" stroke="#00ae88" />
        <path d="M124 75h36m-36 14h22m-22 14h12" stroke="#b2eddb" />
      </g>
      <path d="M207 25q1 11 12 12-11 1-12 12-1-11-12-12 11-1 12-12" fill="#ffbd4a" />
      <g transform="translate(138 36)">
        <g stroke="#00a486" stroke-width="7" stroke-linecap="round">
          <path d="M33 95v7h-4m32-7v7h4M20 79Q8 80 9 91" />
          <path class="wave" d="M75 76q13 5 18-10" />
        </g>
        <path d="M47 56Q31 54 31 43q15 0 16 12 1-18 17-18-1 15-17 19" fill="#13c89e" />
        <rect x="16" y="53" width="63" height="45" rx="17" fill="url(#dashboard-mint)" />
        <rect x="23" y="59" width="49" height="29" rx="12" fill="#edfff9" />
        <g stroke-linecap="round" stroke-width="3">
          <path d="M36 69v4m23-4v4M43 75q4 6 9 0" stroke="#144b41" />
          <path d="M29 77h5m27 0h5" stroke="#ffb289" />
        </g>
      </g>
    </svg>
    <h1 id="empty-title">暂未创建任何代码记录</h1>
    <p>快去创建第一条吧！保存后就能在这里查看学习进度。</p>
    <el-button type="primary" size="large" :icon="Plus" @click="goCreate">新建代码片段</el-button>
  </section>

  <div v-else-if="overview" class="dashboard-page">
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

  <!-- 加载期间隐藏统计和引导，请求失败时保留重试入口 -->
  <section v-else v-loading="loading" class="dashboard-message" :aria-busy="loading">
    <template v-if="!loading">
      <h1 role="alert">看板加载失败</h1>
      <el-button type="primary" plain @click="loadOverview">重新加载</el-button>
    </template>
  </section>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from "vue"
import { useRouter } from "vue-router"
import { Plus } from "@element-plus/icons-vue"
import * as echarts from "echarts/core"
import { BarChart, LineChart, PieChart } from "echarts/charts"
import { GridComponent, LegendComponent, TooltipComponent } from "echarts/components"
import { CanvasRenderer } from "echarts/renderers"
import type { ECharts } from "echarts/core"
import { getOverview, getTrend } from "@/api/stat"
import { useAppStore } from "@/stores/app"
import type { StatOverviewVO } from "@/types/index"

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const router = useRouter()
const appStore = useAppStore()
const loading = ref(true)
const overview = shallowRef<StatOverviewVO>()
const trendDays = ref(30)

// ECharts 的画布使用实际颜色值，读取与按钮相同的主题变量
const primary = getComputedStyle(document.documentElement).getPropertyValue("--cv-primary").trim()
const animate = !window.matchMedia("(prefers-reduced-motion: reduce)").matches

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

// 与顶栏新建按钮共用速查库的创建弹窗
async function goCreate(): Promise<void> {
  await router.push("/snippet")
  appStore.requestCreate()
}

function handleResize(): void {
  langChart.value?.resize()
  masteryChart.value?.resize()
  trendChart.value?.resize()
}

// 有片段时才请求学习曲线并初始化图表
async function loadOverview(): Promise<void> {
  loading.value = true
  try {
    overview.value = await getOverview()
  } catch {
    // 请求拦截器已展示具体原因
    return
  } finally {
    loading.value = false
  }
  if (overview.value.totalCount === 0) {
    return
  }

  // 等待统计区域挂载，切换页面后不再注册监听或发起请求
  await nextTick()
  if (!trendChartRef.value) {
    return
  }
  window.addEventListener("resize", handleResize)
  renderLangChart()
  renderMasteryChart()
  await loadTrend()
}

function renderLangChart(): void {
  if (!langChartRef.value || !overview.value) {
    return
  }
  langChart.value = echarts.init(langChartRef.value)
  const data = overview.value.langDist.map((item) => ({
    name: LANG_LABEL[item.name] || item.name,
    value: item.value
  }))
  langChart.value.setOption({
    animation: animate,
    color: [primary, "#5acbb3", "#f2b957", "#507e78", "#b1d573"],
    tooltip: { trigger: "item" },
    legend: { bottom: 0 },
    series: [
      {
        type: "pie",
        radius: ["40%", "68%"],
        // 首条记录只有一种语言，标签放在右侧以避开底部图例
        startAngle: data.length === 1 ? 180 : 90,
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 6, borderColor: "#fff", borderWidth: 2 },
        label: { show: true, formatter: "{b}\n{c}" },
        data
      }
    ]
  })
}

function renderMasteryChart(): void {
  if (!masteryChartRef.value || !overview.value) {
    return
  }
  masteryChart.value = echarts.init(masteryChartRef.value)
  masteryChart.value.setOption({
    animation: animate,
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
        itemStyle: { color: primary, borderRadius: [4, 4, 0, 0] }
      }
    ]
  })
}

async function loadTrend(): Promise<void> {
  const data = await getTrend(trendDays.value)
  if (!trendChartRef.value) {
    return
  }
  trendChart.value ??= echarts.init(trendChartRef.value)
  trendChart.value.setOption({
    animation: animate,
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
        itemStyle: { color: primary }
      }
    ]
  })
}

onMounted(loadOverview)

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize)
  langChart.value?.dispose()
  masteryChart.value?.dispose()
  trendChart.value?.dispose()
})
</script>

<style lang="scss" scoped>
/* 引导在看板主区居中，窄屏和矮屏可自然换行、滚动 */
.dashboard-message {
  min-height: calc(100svh - 116px);
  padding: 24px 8px 8vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;

  .empty-art {
    width: min(224px, 85%);
    margin-bottom: 20px;
  }

  h1 {
    color: var(--cv-text);
    font-size: clamp(19px, 2vw, 26px);
    font-weight: 700;
  }

  p {
    margin-top: 10px;
    color: var(--cv-text-secondary);
    font-size: clamp(14px, 1.3vw, 16px);
    line-height: 1.75;
    text-wrap: balance;
  }

  .el-button {
    margin-top: 24px;
    height: 44px;
    border-radius: 12px;
    font-size: 16px;
    font-weight: 600;
    box-shadow: 0 4px 10px rgba(0, 132, 98, 0.13);
  }
}

/* 小助手自动招手，系统减少动态效果时保持静止 */
@media (prefers-reduced-motion: no-preference) {
  .wave {
    transform-origin: 75px 76px;
    animation: greet 4s ease-in-out infinite;
  }
}

@keyframes greet {
  0%, 30%, 100% { transform: rotate(0); }
  8%, 22% { transform: rotate(-32deg); }
  15% { transform: rotate(9deg); }
}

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
  border-radius: 18px;
  box-shadow: var(--cv-shadow);
  padding: 24px;
  text-align: center;

  .metric-value {
    font-size: 36px;
    font-weight: 700;
    color: var(--cv-text);

    &.accent {
      color: var(--cv-primary);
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
  border-radius: 18px;
  box-shadow: var(--cv-shadow);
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
