<template>
  <el-dialog
    :model-value="modelValue"
    :title="editId ? '编辑片段' : '新建片段'"
    width="820px"
    :close-on-click-modal="false"
    @update:model-value="emit('update:modelValue', $event)"
    @open="handleOpen"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <div class="form-row">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="如 Java ArrayList 遍历" />
        </el-form-item>
        <el-form-item label="语言" prop="lang">
          <el-select
            v-model="form.lang"
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入新语言"
            class="lang-select"
          >
            <el-option
              v-for="lang in appStore.langOptions"
              :key="lang"
              :label="langLabel(lang)"
              :value="lang"
            />
          </el-select>
        </el-form-item>
      </div>

      <div class="form-row">
        <el-form-item label="分类" prop="category">
          <el-select
            v-model="form.category"
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入新分类"
            class="category-select"
          >
            <el-option
              v-for="item in categoryOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="逗号分隔 如 遍历,lambda" />
        </el-form-item>
      </div>

      <el-form-item label="说明">
        <el-input v-model="form.description" placeholder="一句话说清这个片段解决什么问题" />
      </el-form-item>

      <el-form-item label="代码" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="10"
          class="code-editor"
          placeholder="粘贴代码 逐行填注解"
          @input="rebuildRows"
        />
      </el-form-item>

      <el-form-item label="逐行注解">
        <div class="line-notes">
          <div v-if="rows.length === 0" class="line-empty">先在上方粘贴代码 再逐行写注解</div>
          <div v-for="row in rows" :key="row.lineNo" class="line-row">
            <span class="line-no">{{ row.lineNo }}</span>
            <pre class="line-code code-line">{{ row.code }}</pre>
            <el-input
              v-model="row.note"
              size="small"
              class="line-note"
              placeholder="这一行在做什么"
            />
          </div>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSubmit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue"
import type { FormInstance, FormRules } from "element-plus"
import { ElMessage } from "element-plus"
import { getSnippetDetail, saveSnippet, updateSnippet } from "@/api/snippet"
import { useAppStore } from "@/stores/app"
import type { LineNoteItem, SnippetSaveDTO } from "@/types/index"

interface LineRow {
  lineNo: number
  code: string
  note: string
}

const props = defineProps<{
  modelValue: boolean
  editId?: number
}>()

const emit = defineEmits<{
  (e: "update:modelValue", value: boolean): void
  (e: "saved"): void
}>()

const appStore = useAppStore()

const formRef = ref<FormInstance>()
const saving = ref(false)
const rows = ref<LineRow[]>([])

const form = reactive<SnippetSaveDTO>({
  title: "",
  lang: "java",
  category: "",
  description: "",
  content: "",
  tags: "",
  source: "",
  sourceUrl: "",
  lines: []
})

const categories = computed(() => appStore.categories)

// 当前语言下已有分类 去重后供下拉快速选择
const categoryOptions = computed(() => {
  const set = new Set<string>()
  for (const item of categories.value) {
    const parts = item.name.split("/")
    if (parts[0] === form.lang && parts.length > 1) {
      set.add(parts.slice(1).join("/"))
    }
  }
  return Array.from(set)
})

// 语言友好显示名 未登记的语言原样展示
const LANG_LABELS: Record<string, string> = {
  java: "Java",
  python: "Python",
  frontend: "Frontend"
}

function langLabel(lang: string): string {
  return LANG_LABELS[lang] || lang
}

const rules: FormRules = {
  title: [{ required: true, message: "标题不能为空", trigger: "blur" }],
  lang: [{ required: true, message: "语言不能为空", trigger: "change" }],
  category: [{ required: true, message: "分类不能为空", trigger: "blur" }],
  content: [{ required: true, message: "代码不能为空", trigger: "blur" }]
}

// 打开弹窗时初始化 编辑态拉详情 新建态清空
async function handleOpen(): Promise<void> {
  resetForm()
  if (props.editId) {
    const detail = await getSnippetDetail(props.editId)
    form.title = detail.title
    form.lang = detail.lang
    form.category = detail.category
    form.description = detail.description || ""
    form.content = detail.content
    form.tags = detail.tags || ""
    form.source = detail.source || ""
    form.sourceUrl = detail.sourceUrl || ""
    rebuildRows()
    // 回填已有注解
    const noteMap = new Map<number, string>()
    for (const line of detail.lines) {
      noteMap.set(line.lineNo, line.note)
    }
    for (const row of rows.value) {
      row.note = noteMap.get(row.lineNo) || ""
    }
  }
}

function resetForm(): void {
  form.title = ""
  form.lang = "java"
  form.category = ""
  form.description = ""
  form.content = ""
  form.tags = ""
  form.source = ""
  form.sourceUrl = ""
  form.lines = []
  rows.value = []
}

// 按换行拆分代码 保留已填注解
function rebuildRows(): void {
  const lines = form.content.split("\n")
  const oldNotes = new Map<number, string>()
  for (const row of rows.value) {
    if (row.note) {
      oldNotes.set(row.lineNo, row.note)
    }
  }
  rows.value = lines.map((code, index) => ({
    lineNo: index + 1,
    code,
    note: oldNotes.get(index + 1) || ""
  }))
}

function collectLines(): LineNoteItem[] {
  return rows.value
    .filter((row) => row.note.trim().length > 0)
    .map((row) => ({ lineNo: row.lineNo, note: row.note.trim() }))
}

onMounted(async () => {
  await appStore.refreshMeta()
})

async function handleSubmit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    form.lines = collectLines()
    if (props.editId) {
      form.id = props.editId
      await updateSnippet({ ...form })
      ElMessage.success("已保存")
    } else {
      await saveSnippet({ ...form })
      ElMessage.success("已创建")
    }
    // 保存成功后刷新全局字典 让所有页面的语言与分类即时同步
    await appStore.refreshMeta()
    emit("saved")
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
// 弹窗限高并内部滚动 保持居中 不撑出页面纵向滚动栏
:deep(.el-dialog) {
  display: flex;
  flex-direction: column;
  max-height: 90vh;
  margin: 5vh auto;
}

:deep(.el-dialog__body) {
  flex: 1;
  overflow: auto;
}

.form-row {
  display: flex;
  gap: 16px;

  :deep(.el-form-item) {
    flex: 1;
  }
}

.category-select,
.lang-select {
  width: 100%;
}

.code-editor {
  :deep(textarea) {
    font-family: "JetBrains Mono", Consolas, Monaco, monospace;
    font-size: 15px;
  }
}

.line-notes {
  width: 100%;
  max-height: 300px;
  overflow: auto;
  border: 1px solid var(--cv-border);
  border-radius: 6px;

  .line-empty {
    padding: 20px;
    text-align: center;
    color: var(--cv-text-secondary);
    font-size: 14px;
  }

  .line-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 4px 10px;
    border-bottom: 1px solid var(--cv-border);

    &:last-child {
      border-bottom: none;
    }

    .line-no {
      width: 32px;
      text-align: right;
      color: var(--cv-text-secondary);
      font-size: 13px;
      flex-shrink: 0;
    }

    .line-code {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      max-height: 26px;
    }

    .line-note {
      width: 220px;
      flex-shrink: 0;
    }
  }
}
</style>
