<template>
  <div class="review-page">
    <div v-if="loading" v-loading="loading" class="review-loading" />

    <!-- 目标选择阶段 -->
    <div v-else-if="phase === 'setup'" class="setup-card">
      <div class="setup-head">
        <div class="setup-title">今日复习目标</div>
        <el-radio-group v-model="mode">
          <el-radio-button value="auto">系统自排</el-radio-button>
          <el-radio-button value="custom">自定义选择</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 筛选与搜索 -->
      <div class="filter-row">
        <el-select
          v-if="availableLangs.length > 3"
          v-model="langFilter"
          placeholder="全部语言"
          class="lang-select"
        >
          <el-option label="全部" value="" />
          <el-option
            v-for="lang in availableLangs"
            :key="lang"
            :label="langLabel(lang)"
            :value="lang"
          />
        </el-select>
        <el-radio-group v-else v-model="langFilter" class="lang-filter">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button v-for="lang in availableLangs" :key="lang" :value="lang">
            {{ langLabel(lang) }}
          </el-radio-button>
        </el-radio-group>
        <el-select
          v-model="categoryFilter"
          placeholder="详细分类"
          clearable
          class="cat-select"
        >
          <el-option v-for="c in availableCategories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-input
          v-model="keyword"
          placeholder="搜标题 / 说明 / 代码"
          clearable
          class="kw-input"
        />
      </div>

      <div class="setup-body">
        <!-- 系统自排 -->
        <div v-if="mode === 'auto'">
          <div class="setup-tip">
            系统按复习间隔（忘了1天 / 想起2天 / 太简单3天）排好 {{ filteredDue.length }} 张，
            优先到期最早、最久没看的片段
          </div>
          <div class="candidate-list">
            <div v-for="item in displayedDue" :key="item.id" class="candidate-item">
              <div class="cand-top">
                <el-tag :type="langType(item.lang)" size="small">{{ item.lang }}</el-tag>
                <span class="cand-title">{{ item.title }}</span>
                <span class="cand-cat">{{ item.category }}</span>
                <span class="cand-stars">{{ starText(item.mastery) }}</span>
                <span class="cand-due">{{ dueText(item.nextReviewAt) }}</span>
              </div>
              <div v-if="item.description" class="cand-desc">{{ item.description }}</div>
              <pre v-if="item.preview" class="cand-preview">{{ item.preview }}</pre>
            </div>
            <div v-if="filteredDue.length === 0" class="empty-tip">没有符合条件的片段</div>
            <div v-else-if="displayedDue.length < filteredDue.length" class="load-more" @click="loadMore">
              加载更多（已显示 {{ displayedDue.length }} / {{ filteredDue.length }}）
            </div>
          </div>
        </div>

        <!-- 自定义选择 -->
        <div v-else>
          <div class="setup-tip">
            勾选今天想复习的片段，已选 {{ planCount }} 个，共 {{ filteredCandidates.length }} 个候选
          </div>
          <div class="candidate-list">
            <div
              v-for="item in displayedCandidates"
              :key="item.id"
              class="candidate-item selectable"
              :class="{ checked: selectedIds.includes(item.id) }"
              @click="toggleSelect(item.id)"
            >
              <div class="cand-top">
                <span class="cand-check" :class="{ on: selectedIds.includes(item.id) }" />
                <el-tag :type="langType(item.lang)" size="small">{{ item.lang }}</el-tag>
                <span class="cand-title">{{ item.title }}</span>
                <span class="cand-cat">{{ item.category }}</span>
                <span class="cand-stars">{{ starText(item.mastery) }}</span>
                <span class="cand-due">{{ dueText(item.nextReviewAt) }}</span>
              </div>
              <div v-if="item.description" class="cand-desc">{{ item.description }}</div>
              <pre v-if="item.preview" class="cand-preview">{{ item.preview }}</pre>
            </div>
            <div v-if="filteredCandidates.length === 0" class="empty-tip">没有符合条件的片段</div>
            <div v-else-if="displayedCandidates.length < filteredCandidates.length" class="load-more" @click="loadMore">
              加载更多（已显示 {{ displayedCandidates.length }} / {{ filteredCandidates.length }}）
            </div>
          </div>
        </div>
      </div>

      <div class="setup-foot">
        <el-button type="primary" size="large" :disabled="planCount === 0" @click="startReview">
          开始复习（{{ planCount }} 张）
        </el-button>
      </div>
    </div>

    <!-- 翻面复习阶段 -->
    <div v-else-if="current" class="review-card">
      <div class="review-guide">
        <span class="guide-text">
          先回忆 再点「显示答案」翻面 最后按掌握程度打分
          <span class="guide-extra">忘了 1天后 · 想起 2天后 · 太简单 3天后</span>
        </span>
        <el-button text size="small" class="replan-btn" @click="replan">重新安排复习</el-button>
      </div>

      <div class="review-progress">
        第 {{ index + 1 }} / {{ queue.length }} 张
        <el-progress
          :percentage="Math.round((index / queue.length) * 100)"
          :stroke-width="8"
          class="progress-bar"
        />
      </div>

      <div class="card-head">
        <el-tag :type="langType(current.lang)" size="small">{{ current.lang }}</el-tag>
        <span class="card-title">{{ current.title }}</span>
        <span class="card-category">{{ current.category }}</span>
      </div>

      <div v-if="current.description" class="card-desc">{{ current.description }}</div>

      <div v-if="!revealed" class="reveal-area">
        <div class="reveal-tip">先在心里回想这段代码 想好再翻面</div>
        <el-button type="primary" size="large" class="reveal-btn" @click="reveal">
          显示答案
          <span class="reveal-kbd">空格</span>
        </el-button>
      </div>

      <template v-else>
        <div class="card-code">
          <div
            v-for="(lineHtml, lineIndex) in highlighted"
            :key="lineIndex"
            class="code-row"
          >
            <span class="row-no">{{ lineIndex + 1 }}</span>
            <span class="row-code code-line" v-html="lineHtml" />
          </div>
        </div>

        <div class="card-actions">
          <el-button size="large" type="danger" plain class="action-btn" @click="answer('again')">
            <span class="action-label">忘了</span>
            <span class="action-hint">{{ againDays }} 天后</span>
          </el-button>
          <el-button size="large" type="primary" class="action-btn" @click="answer('good')">
            <span class="action-label">想起</span>
            <span class="action-hint">{{ goodDays }} 天后</span>
          </el-button>
          <el-button size="large" type="success" plain class="action-btn" @click="answer('easy')">
            <span class="action-label">太简单</span>
            <span class="action-hint">{{ easyDays }} 天后</span>
          </el-button>
        </div>
        <div class="action-shortcut">也可按键盘 1 忘了 · 2 想起 · 3 太简单</div>
      </template>
    </div>

    <!-- 完成态 -->
    <div v-else class="review-done">
      <el-result
        icon="success"
        title="今日复习完成"
        :sub-title="`本次共复习 ${queue.length} 张`"
      >
        <template #extra>
          <el-button @click="backToSetup">再选一批</el-button>
          <el-button type="primary" @click="router.push('/dashboard')">看数据</el-button>
        </template>
      </el-result>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue"
import { useRouter } from "vue-router"
import { ElMessage } from "element-plus"
import { listCandidates, listDue, submitReview } from "@/api/review"
import { highlightCode } from "@/utils/highlight"
import { useUserStore } from "@/stores/user"
import { useAppStore } from "@/stores/app"
import type { SnippetVO } from "@/types/index"

const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

// 复习会话持久化到本地 中途退出后可续上进度 按用户隔离
interface ReviewSession {
  queue: SnippetVO[]
  index: number
  mode: "auto" | "custom"
}

function sessionKey(): string {
  const uid = userStore.userInfo?.id ?? "anon"
  return `codevault_review_session_${uid}`
}

const phase = ref<"setup" | "review">("setup")
const mode = ref<"auto" | "custom">("auto")
const loading = ref(false)

const dueList = ref<SnippetVO[]>([])
const candidates = ref<SnippetVO[]>([])
const selectedIds = ref<number[]>([])

const langFilter = ref("")
const categoryFilter = ref("")
const keyword = ref("")

const queue = ref<SnippetVO[]>([])
const index = ref(0)
const startTime = ref(0)
const revealed = ref(false)

const current = computed(() => queue.value[index.value] || null)

// 复习间隔 固定 忘了 1 天 想起 2 天 太简单 3 天
const againDays = 1
const goodDays = 2
const easyDays = 3

// 语言友好显示名 未登记的语言原样展示
const LANG_LABELS: Record<string, string> = {
  java: "Java",
  python: "Python",
  frontend: "Frontend"
}

function langLabel(lang: string): string {
  return LANG_LABELS[lang] || lang
}

// 可选语言 来自全局字典 与列表页保持同一份数据源 自定义语言也会出现
const availableLangs = computed(() => appStore.langOptions)

// 候选分类 跟随语言筛选动态取值
const availableCategories = computed(() => {
  const src = mode.value === "auto" ? dueList.value : candidates.value
  const set = new Set<string>()
  for (const it of src) {
    if (!langFilter.value || it.lang === langFilter.value) {
      if (it.category) {
        set.add(it.category)
      }
    }
  }
  return Array.from(set).sort()
})

function matches(item: SnippetVO): boolean {
  if (langFilter.value && item.lang !== langFilter.value) {
    return false
  }
  if (categoryFilter.value && item.category !== categoryFilter.value) {
    return false
  }
  if (keyword.value) {
    const kw = keyword.value.toLowerCase()
    const hay = `${item.title} ${item.description} ${item.preview}`.toLowerCase()
    if (!hay.includes(kw)) {
      return false
    }
  }
  return true
}

const filteredDue = computed(() => dueList.value.filter(matches))
const filteredCandidates = computed(() => candidates.value.filter(matches))

// 候选分页渲染 只渲染前 N 条避免一次挂载数百个节点造成卡顿
const pageSize = 50
const visibleCount = ref(pageSize)

const displayedDue = computed(() => filteredDue.value.slice(0, visibleCount.value))
const displayedCandidates = computed(() => filteredCandidates.value.slice(0, visibleCount.value))

function loadMore(): void {
  visibleCount.value += pageSize
}

const planCount = computed(() =>
  mode.value === "auto"
    ? filteredDue.value.length
    : filteredCandidates.value.filter((c) => selectedIds.value.includes(c.id)).length
)

const highlighted = computed(() => {
  if (!current.value) {
    return []
  }
  return highlightCode(current.value.content || "", current.value.lang).lines
})

function langType(lang: string): "success" | "warning" | "danger" | "primary" | "info" {
  if (lang === "python") {
    return "success"
  }
  if (lang === "java") {
    return "danger"
  }
  if (lang === "frontend") {
    return "primary"
  }
  return "info"
}

// 掌握度用纯文本星号展示 比 el-rate 轻量 避免大量组件渲染卡顿
function starText(mastery: number): string {
  const m = Math.max(0, Math.min(5, mastery || 0))
  return "★".repeat(m) + "☆".repeat(5 - m)
}

function dueText(time: string): string {
  if (!time) {
    return "未安排"
  }
  const d = new Date(time.replace(" ", "T"))
  if (Number.isNaN(d.getTime())) {
    return "未安排"
  }
  const now = new Date()
  const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const startTarget = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  const diffDays = Math.round((startTarget.getTime() - startToday.getTime()) / 86400000)
  if (diffDays < 0) {
    return diffDays === -1 ? "昨天" : `${-diffDays} 天前`
  }
  if (diffDays === 0) {
    return "今天"
  }
  if (diffDays === 1) {
    return "明天"
  }
  return `${diffDays} 天后`
}

function toggleSelect(id: number): void {
  const i = selectedIds.value.indexOf(id)
  if (i >= 0) {
    selectedIds.value.splice(i, 1)
  } else {
    selectedIds.value.push(id)
  }
}

function startReview(): void {
  if (mode.value === "auto") {
    queue.value = filteredDue.value
  } else {
    queue.value = filteredCandidates.value.filter((c) => selectedIds.value.includes(c.id))
  }
  if (queue.value.length === 0) {
    ElMessage.warning("请先选择要复习的片段")
    return
  }
  phase.value = "review"
  index.value = 0
  revealed.value = false
  startTime.value = Date.now()
  saveSession()
}

function backToSetup(): void {
  clearSession()
  phase.value = "setup"
  index.value = 0
  queue.value = []
  selectedIds.value = []
}

// 主动放弃本轮 重新安排复习
function replan(): void {
  backToSetup()
}

function reveal(): void {
  revealed.value = true
  startTime.value = Date.now()
}

function saveSession(): void {
  const session: ReviewSession = {
    queue: queue.value,
    index: index.value,
    mode: mode.value
  }
  localStorage.setItem(sessionKey(), JSON.stringify(session))
}

function clearSession(): void {
  localStorage.removeItem(sessionKey())
}

// 恢复未完成会话 中途退出后再进来能接着复习
function restoreSession(): void {
  const raw = localStorage.getItem(sessionKey())
  if (!raw) {
    return
  }
  try {
    const session = JSON.parse(raw) as ReviewSession
    if (Array.isArray(session.queue) && session.queue.length > 0 && session.index < session.queue.length) {
      queue.value = session.queue
      index.value = session.index
      mode.value = session.mode
      phase.value = "review"
      revealed.value = false
      startTime.value = Date.now()
      ElMessage.info(`已续上上次进度 继续复习第 ${session.index + 1} / ${session.queue.length} 张`)
    } else {
      clearSession()
    }
  } catch {
    clearSession()
  }
}

async function answer(result: string): Promise<void> {
  if (!current.value) {
    return
  }
  const costSeconds = Math.round((Date.now() - startTime.value) / 1000)
  const intervalDays = await submitReview(current.value.id, result, costSeconds)
  ElMessage.success(`已记录 · ${intervalDays} 天后再见`)
  index.value += 1
  revealed.value = false
  startTime.value = Date.now()
  if (index.value >= queue.value.length) {
    clearSession()
  } else {
    saveSession()
  }
}

// 空格翻面 数字键 1 2 3 打分
function handleKeydown(event: KeyboardEvent): void {
  if (phase.value !== "review" || loading.value || !current.value) {
    return
  }
  if (event.code === "Space") {
    event.preventDefault()
    if (!revealed.value) {
      reveal()
    }
    return
  }
  if (!revealed.value) {
    return
  }
  if (event.key === "1") {
    answer("again")
  } else if (event.key === "2") {
    answer("good")
  } else if (event.key === "3") {
    answer("easy")
  }
}

// 切换语言或模式时清空分类 避免残留无效筛选
watch(langFilter, () => {
  categoryFilter.value = ""
})

watch(mode, () => {
  categoryFilter.value = ""
})

// 筛选条件变化时重置可见数量 避免停留在靠后的分页位置
watch([langFilter, categoryFilter, mode, keyword], () => {
  visibleCount.value = pageSize
})

onMounted(async () => {
  loading.value = true
  try {
    const [due, cands] = await Promise.all([listDue(100), listCandidates(500), appStore.refreshMeta()])
    dueList.value = due
    candidates.value = cands
  } finally {
    loading.value = false
  }
  window.addEventListener("keydown", handleKeydown)
  // 恢复未完成会话 若存在则直接续上 否则留在目标选择
  restoreSession()
})

onBeforeUnmount(() => {
  window.removeEventListener("keydown", handleKeydown)
})
</script>

<style lang="scss" scoped>
.review-page {
  // 固定一屏高度 消除外层滚动 内容在卡片内部滚动 116 = 顶栏 60 + 主区上下留白 56
  height: calc(100vh - 116px);
  display: flex;
  align-items: stretch;
  justify-content: center;
  overflow: hidden;
}

.review-loading {
  height: 400px;
}

.setup-card {
  width: 840px;
  max-width: 100%;
  height: 100%;
  max-height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);

  .setup-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
    margin-bottom: 16px;

    .setup-title {
      font-size: 20px;
      font-weight: 600;
    }
  }

  .filter-row {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
    margin-bottom: 12px;

    .lang-select {
      width: 160px;
    }

    .cat-select {
      width: 160px;
    }

    .kw-input {
      width: 200px;
      flex: 1;
      min-width: 140px;
    }
  }

  .setup-body {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;

    // auto / custom 两个分支都要撑满剩余空间
    > div {
      flex: 1;
      min-height: 0;
      display: flex;
      flex-direction: column;
    }
  }

  .setup-tip {
    flex-shrink: 0;
    font-size: 14px;
    color: var(--cv-text-secondary);
    background: var(--cv-bg);
    border-radius: 8px;
    padding: 10px 14px;
    margin-bottom: 12px;
    line-height: 1.6;
  }

  .candidate-list {
    flex: 1;
    min-height: 0;
    overflow: auto;
    border: 1px solid var(--cv-border);
    border-radius: 8px;
  }

  .candidate-item {
    padding: 12px 14px;
    border-bottom: 1px solid var(--cv-border);

    &:last-child {
      border-bottom: none;
    }

    &.selectable {
      cursor: pointer;
    }

    &.selectable:hover,
    &.checked {
      background: var(--cv-bg);
    }

    .cand-top {
      display: flex;
      align-items: center;
      gap: 8px;

      .cand-check {
        width: 16px;
        height: 16px;
        border: 1.5px solid var(--cv-border);
        border-radius: 4px;
        flex-shrink: 0;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        transition: all 0.15s;

        &.on {
          background: var(--cv-primary);
          border-color: var(--cv-primary);

          &::after {
            content: "";
            width: 8px;
            height: 4px;
            border-left: 2px solid #fff;
            border-bottom: 2px solid #fff;
            transform: rotate(-45deg) translate(0, -1px);
          }
        }
      }

      .cand-title {
        font-size: 15px;
        font-weight: 600;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .cand-cat {
        flex: 1;
        font-size: 13px;
        color: var(--cv-text-secondary);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .cand-stars {
        flex-shrink: 0;
        font-size: 13px;
        color: #f7ba2a;
        letter-spacing: 1px;
      }

      .cand-due {
        font-size: 13px;
        color: var(--cv-text-secondary);
        flex-shrink: 0;
        min-width: 44px;
        text-align: right;
      }
    }

    .cand-desc {
      margin-top: 6px;
      margin-left: 26px;
      font-size: 13px;
      color: var(--cv-text-secondary);
      line-height: 1.5;
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 1;
      -webkit-box-orient: vertical;
    }

    .cand-preview {
      margin: 8px 0 0 26px;
      padding: 8px 10px;
      background: var(--cv-bg);
      border-radius: 6px;
      font-size: 13px;
      line-height: 1.5;
      color: var(--cv-text);
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      white-space: pre-wrap;
      word-break: break-all;
      font-family: "JetBrains Mono", Consolas, monospace;
    }
  }

  .empty-tip {
    padding: 24px;
    text-align: center;
    font-size: 14px;
    color: var(--cv-text-secondary);
  }

  .load-more {
    padding: 12px;
    text-align: center;
    font-size: 14px;
    color: var(--cv-primary);
    cursor: pointer;

    &:hover {
      background: var(--cv-bg);
    }
  }

  .setup-foot {
    margin-top: 16px;
    display: flex;
    justify-content: center;

    .el-button {
      min-width: 200px;
    }
  }
}

.review-card {
  width: 800px;
  max-width: 100%;
  height: 100%;
  max-height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);

  .review-guide {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-size: 14px;
    color: var(--cv-text-secondary);
    background: var(--cv-bg);
    border-radius: 8px;
    padding: 10px 14px;
    margin-bottom: 16px;
    line-height: 1.6;

    .guide-text {
      flex: 1;
    }

    .guide-extra {
      color: var(--cv-primary);
    }

    .replan-btn {
      flex-shrink: 0;
    }
  }

  .review-progress {
    font-size: 14px;
    color: var(--cv-text-secondary);
    margin-bottom: 16px;

    .progress-bar {
      margin-top: 8px;
    }
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 10px;

    .card-title {
      font-size: 18px;
      font-weight: 600;
    }

    .card-category {
      margin-left: auto;
      font-size: 14px;
      color: var(--cv-text-secondary);
    }
  }

  .card-desc {
    margin-top: 10px;
    font-size: 14px;
    color: var(--cv-text-secondary);
  }

  .reveal-area {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 16px;
    padding: 48px 0;

    .reveal-tip {
      font-size: 14px;
      color: var(--cv-text-secondary);
    }

    .reveal-btn {
      .reveal-kbd {
        margin-left: 10px;
        font-size: 12px;
        opacity: 0.75;
        border: 1px solid rgba(255, 255, 255, 0.5);
        border-radius: 4px;
        padding: 1px 6px;
      }
    }
  }

  .card-code {
    flex: 1;
    min-height: 0;
    margin: 16px 0;
    padding: 14px;
    background: #fbfcfd;
    border-radius: 8px;
    overflow: auto;

    .code-row {
      display: flex;

      .row-no {
        width: 40px;
        text-align: right;
        padding-right: 12px;
        color: #b0b3b8;
        font-size: 13px;
        user-select: none;
        flex-shrink: 0;
        font-family: "JetBrains Mono", Consolas, monospace;
      }

      .row-code {
        flex: 1;
      }
    }
  }

  .card-actions {
    display: flex;
    justify-content: center;
    gap: 16px;

    .action-btn {
      flex: 1;
      max-width: 180px;
      height: 64px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;

      .action-label {
        font-size: 16px;
        font-weight: 600;
      }

      .action-hint {
        margin-top: 2px;
        font-size: 13px;
        opacity: 0.85;
      }
    }
  }

  .action-shortcut {
    margin-top: 12px;
    text-align: center;
    font-size: 13px;
    color: var(--cv-text-secondary);
  }
}

.review-done {
  padding: 24px;
}

// 桌面端放大 复习卡片与候选列表更宽敞 移动端保持默认
@media (min-width: 641px) {
  .setup-card {
    width: 920px;

    // 详细分类与搜索框更宽更高 便于点选与输入
    .filter-row {
      .cat-select {
        width: 200px;
      }

      .kw-input {
        width: 280px;
      }
    }
  }

  .review-card {
    width: 880px;

    .card-head .card-title {
      font-size: 20px;
    }
  }

  .candidate-item .cand-top .cand-title {
    font-size: 16px;
  }
}

@media (max-width: 640px) {
  .review-page {
    height: auto;
    min-height: calc(100vh - 84px);
    align-items: flex-start;
    overflow: visible;
    padding: 12px;
  }

  .setup-card,
  .review-card {
    height: auto;
    padding: 16px;
  }

  .setup-card {
    .setup-head {
      flex-direction: column;
      align-items: flex-start;
    }

    .setup-body {
      // 移动端不用 flex 撑满 分支回到自然高度
      > div {
        display: block;
      }
    }

    .candidate-list {
      flex: none;
      max-height: 320px;
    }

    .cand-top {
      flex-wrap: wrap;

      .cand-stars {
        margin-left: auto;
      }
    }

    .cand-desc,
    .cand-preview {
      margin-left: 0;
    }
  }

  .review-card {
    .review-guide {
      font-size: 12px;
    }

    .card-head {
      flex-wrap: wrap;

      .card-title {
        font-size: 15px;
      }
    }

    .card-actions {
      gap: 8px;

      .action-btn {
        height: 56px;
        max-width: none;

        .action-label {
          font-size: 14px;
        }

        .action-hint {
          font-size: 11px;
        }
      }
    }

    .card-code {
      flex: none;
      max-height: 280px;
    }
  }
}
</style>
