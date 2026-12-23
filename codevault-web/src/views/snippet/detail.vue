<template>
  <div v-loading="loading" class="detail-page">
    <div v-if="detail" class="detail-body">
      <!-- 顶部操作栏 -->
      <div class="detail-head">
        <el-button link @click="router.push('/snippet')">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
        <el-tag :type="langType(detail.lang)" size="small">{{ detail.lang }}</el-tag>
        <span class="head-title">{{ detail.title }}</span>
        <span class="head-meta">{{ detail.category }} · {{ detail.lineCount }} 行</span>
        <div class="head-actions">
          <el-rate
            v-model="masteryValue"
            :max="5"
            clearable
            class="mastery-rate"
            @change="handleMastery"
          />
          <el-button link type="primary" @click="editVisible = true">编辑</el-button>
          <el-button link type="danger" @click="handleDelete">删除</el-button>
        </div>
      </div>

      <!-- 说明与来源 -->
      <div v-if="detail.description || detail.sourceUrl" class="detail-desc">
        <span v-if="detail.description" class="desc-text">{{ detail.description }}</span>
        <a
          v-if="detail.sourceUrl"
          :href="detail.sourceUrl"
          target="_blank"
          class="source-link"
        >
          来源 {{ detail.source || "查看原文" }}
          <el-icon><Link /></el-icon>
        </a>
      </div>

      <!-- 阅读器主体 -->
      <div class="reader">
        <!-- 左侧代码区 -->
        <div class="code-panel">
          <div
            v-for="(lineHtml, index) in highlighted"
            :key="index"
            class="code-row"
            :class="{ selected: selectedLine === index + 1, noted: hasNote(index + 1) }"
            @click="selectLine(index + 1)"
          >
            <span class="row-no">{{ index + 1 }}</span>
            <span class="row-dot" :class="{ on: hasNote(index + 1) }" />
            <span class="row-code code-line" v-html="lineHtml" />
          </div>
        </div>

        <!-- 右侧注解面板 -->
        <div class="note-panel">
          <div class="note-head">
            <span>第 {{ selectedLine }} 行</span>
            <el-button
              v-if="hasNote(selectedLine)"
              link
              type="danger"
              size="small"
              @click="clearNote"
            >
              清除注解
            </el-button>
          </div>
          <pre class="note-code code-line">{{ currentLineCode }}</pre>
          <el-input
            v-model="draftNote"
            type="textarea"
            :rows="4"
            class="note-input"
            placeholder="写清楚这一行在做什么 为什么这么写"
          />
          <el-button type="primary" class="note-save" @click="saveNote">保存注解</el-button>
          <div class="note-tip">
            已有注解的行在左侧带标记 点击任意行即可逐行补充
          </div>
        </div>
      </div>
    </div>

    <SnippetForm
      v-model="editVisible"
      :edit-id="detail?.id"
      @saved="reload"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue"
import { useRoute, useRouter } from "vue-router"
import { ElMessage, ElMessageBox } from "element-plus"
import {
  getSnippetDetail,
  removeSnippet,
  saveLines,
  updateMastery
} from "@/api/snippet"
import { highlightCode } from "@/utils/highlight"
import { useAppStore } from "@/stores/app"
import type { SnippetDetailVO } from "@/types/index"
import SnippetForm from "@/components/SnippetForm.vue"

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const detail = ref<SnippetDetailVO | null>(null)
const highlighted = ref<string[]>([])
const notes = ref<Record<number, string>>({})
const selectedLine = ref(1)
const draftNote = ref("")
const editVisible = ref(false)
const prevMastery = ref(0)

// 掌握度本地值 点击星星即时响应 保存走 handleMastery
const masteryValue = ref(0)

const currentLineCode = computed(() => {
  if (!detail.value) {
    return ""
  }
  const lines = detail.value.content.split("\n")
  return lines[selectedLine.value - 1] || ""
})

function hasNote(lineNo: number): boolean {
  return Boolean(notes.value[lineNo])
}

function selectLine(lineNo: number): void {
  selectedLine.value = lineNo
  draftNote.value = notes.value[lineNo] || ""
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const id = Number(route.params.id)
    detail.value = await getSnippetDetail(id)
    masteryValue.value = detail.value.mastery
    prevMastery.value = detail.value.mastery
    const result = highlightCode(detail.value.content, detail.value.lang)
    highlighted.value = result.lines
    const map: Record<number, string> = {}
    for (const line of detail.value.lines) {
      map[line.lineNo] = line.note
    }
    notes.value = map
    selectLine(1)
  } finally {
    loading.value = false
  }
}

async function reload(): Promise<void> {
  await load()
}

async function saveNote(): Promise<void> {
  if (!detail.value) {
    return
  }
  const text = draftNote.value.trim()
  if (text) {
    notes.value[selectedLine.value] = text
  } else {
    delete notes.value[selectedLine.value]
  }
  notes.value = { ...notes.value }
  const lines = Object.entries(notes.value).map(([no, note]) => ({
    lineNo: Number(no),
    note
  }))
  await saveLines(detail.value.id, lines)
  ElMessage.success("注解已保存")
}

async function clearNote(): Promise<void> {
  if (!detail.value) {
    return
  }
  delete notes.value[selectedLine.value]
  notes.value = { ...notes.value }
  draftNote.value = ""
  const lines = Object.entries(notes.value).map(([no, note]) => ({
    lineNo: Number(no),
    note
  }))
  await saveLines(detail.value.id, lines)
  ElMessage.success("注解已清除")
}

async function handleMastery(value: number): Promise<void> {
  if (!detail.value) {
    return
  }
  const old = prevMastery.value
  try {
    await updateMastery(detail.value.id, value)
    prevMastery.value = value
    detail.value.mastery = value
    ElMessage.success("掌握度已更新")
  } catch (error) {
    // 接口失败回滚到旧值
    masteryValue.value = old
    if (detail.value) {
      detail.value.mastery = old
    }
    ElMessage.error("掌握度保存失败")
  }
}

async function handleDelete(): Promise<void> {
  if (!detail.value) {
    return
  }
  await ElMessageBox.confirm("删除后不可恢复 确定删除这个片段吗", "删除确认", {
    type: "warning",
    confirmButtonText: "删除",
    cancelButtonText: "取消"
  })
  await removeSnippet(detail.value.id)
  // 删除后刷新全局字典 语言删空时筛选按钮在各页面即时消失
  await appStore.refreshMeta()
  ElMessage.success("已删除")
  router.push("/snippet")
}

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

onMounted(load)
</script>

<style lang="scss" scoped>
.detail-page {
  // 固定一屏高度 116 = 顶栏 60 + 主区上下留白 56 内部滚动不外溢
  height: calc(100vh - 116px);
}

.detail-body {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 18px;
  box-shadow: var(--cv-shadow);
  overflow: hidden;
}

.detail-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid var(--cv-border);

  .head-title {
    font-size: 18px;
    font-weight: 600;
  }

  .head-meta {
    font-size: 14px;
    color: var(--cv-text-secondary);
  }

  .head-actions {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-left: auto;
  }
}

.detail-desc {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 10px 20px;
  border-bottom: 1px solid var(--cv-border);
  font-size: 14px;
  color: var(--cv-text-secondary);

  .source-link {
    margin-left: auto;
    color: var(--cv-primary);
    text-decoration: none;
    display: flex;
    align-items: center;
    gap: 4px;
  }
}

.reader {
  flex: 1;
  display: flex;
  min-height: 0;
}

.code-panel {
  flex: 1;
  overflow: auto;
  background: #f9fdfb;
}

.code-row {
  display: flex;
  align-items: stretch;
  cursor: pointer;

  &:hover {
    background: var(--cv-bg);
  }

  &.selected {
    background: var(--cv-mint);
  }

  .row-no {
    width: 52px;
    text-align: right;
    padding-right: 14px;
    color: #72897f;
    font-size: 13px;
    user-select: none;
    flex-shrink: 0;
    font-family: "JetBrains Mono", Consolas, monospace;
  }

  .row-dot {
    width: 8px;
    flex-shrink: 0;
    display: flex;
    align-items: center;

    &.on::after {
      content: "";
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #f7ba2a;
    }
  }

  .row-code {
    padding: 0 12px;
    flex: 1;
  }
}

.note-panel {
  width: 340px;
  border-left: 1px solid var(--cv-border);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: var(--cv-panel);

  .note-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 15px;
    font-weight: 600;
  }

  .note-code {
    padding: 10px;
    background: var(--cv-bg);
    border-radius: 6px;
    overflow: auto;
    white-space: pre-wrap;
  }

  .note-save {
    width: 100%;
  }

  .note-tip {
    font-size: 13px;
    color: var(--cv-text-secondary);
    line-height: 1.6;
  }
}

// 桌面端放大 注解面板更宽 标题与行号更清晰 移动端保持默认
@media (min-width: 641px) {
  .detail-head {
    .head-title {
      font-size: 20px;
    }

    .head-meta {
      font-size: 15px;
    }
  }

  .code-row {
    .row-no {
      width: 60px;
      font-size: 14px;
    }
  }

  .note-panel {
    width: 400px;
  }
}
</style>
