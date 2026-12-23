<template>
  <div class="snippet-page">
    <!-- 筛选栏 -->
    <div class="filter-bar">
      <!-- 语言超过 3 个时收起为下拉 避免按钮挤占空间 -->
      <el-select
        v-if="langOptions.length > 3"
        v-model="query.lang"
        placeholder="全部语言"
        class="lang-select"
        @change="handleSearch"
      >
        <el-option label="全部" value="" />
        <el-option
          v-for="lang in langOptions"
          :key="lang"
          :label="langLabel(lang)"
          :value="lang"
        />
      </el-select>
      <el-radio-group
        v-else
        v-model="query.lang"
        class="lang-group"
        @change="handleSearch"
      >
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button v-for="lang in langOptions" :key="lang" :value="lang">
          {{ langLabel(lang) }}
        </el-radio-button>
      </el-radio-group>

      <el-select
        v-model="selectedCategory"
        placeholder="详细分类"
        clearable
        class="category-select"
        @change="handleCategoryChange"
      >
        <el-option
          v-for="item in appStore.categories"
          :key="item.name"
          :label="`${item.name} (${item.value})`"
          :value="item.name"
        />
      </el-select>

      <el-switch
        v-model="masteredOnly"
        active-text="只看熟练"
        @change="handleSearch"
      />

      <el-tag v-if="query.keyword" closable class="search-tag" @close="clearSearch">
        搜索：{{ query.keyword }}
      </el-tag>
    </div>

    <!-- 列表 -->
    <div v-loading="loading" class="snippet-grid">
      <el-empty v-if="!loading && list.length === 0" description="没有匹配的片段 换个关键词或点右上角新建" />
      <div
        v-for="item in list"
        :key="item.id"
        class="snippet-card"
        @click="goDetail(item.id)"
      >
        <div class="card-head">
          <el-tag :type="langType(item.lang)" size="small">{{ item.lang }}</el-tag>
          <span class="card-title">{{ item.title }}</span>
        </div>
        <div class="card-desc">{{ item.description || "暂无说明" }}</div>
        <pre class="card-preview code-line">{{ item.preview }}</pre>
        <div class="card-foot">
          <span class="foot-item">{{ item.category }}</span>
          <span class="foot-item">{{ item.lineCount }} 行</span>
          <span class="foot-item">{{ item.noteCount || 0 }} 条注解</span>
          <el-rate
            :model-value="item.mastery"
            disabled
            size="small"
            class="mastery-rate"
          />
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.current"
        :page-size="query.size"
        :total="total"
        :pager-count="5"
        layout="prev, pager, next, total"
        @current-change="fetchList"
      />
    </div>

    <!-- 新建与编辑弹窗 -->
    <SnippetForm
      v-model="formVisible"
      :edit-id="editId"
      @saved="handleSaved"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from "vue"
import { useRouter } from "vue-router"
import { pageSnippet } from "@/api/snippet"
import { useAppStore } from "@/stores/app"
import type { SnippetQuery, SnippetVO } from "@/types/index"
import SnippetForm from "@/components/SnippetForm.vue"

const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const list = ref<SnippetVO[]>([])
const total = ref(0)
const selectedCategory = ref("")
const masteredOnly = ref(false)
const formVisible = ref(false)
const editId = ref<number | undefined>(undefined)

const query = reactive<SnippetQuery>({
  current: 1,
  size: 12,
  lang: "",
  category: "",
  keyword: "",
  mastered: false
})

async function fetchList(): Promise<void> {
  loading.value = true
  try {
    const data = await pageSnippet(query)
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch(): void {
  query.current = 1
  query.mastered = masteredOnly.value || undefined
  fetchList()
}

function handleCategoryChange(value: string): void {
  if (value) {
    const parts = value.split("/")
    query.lang = parts[0] || ""
    query.category = parts[1] || ""
  } else {
    query.category = ""
  }
  handleSearch()
}

function goDetail(id: number): void {
  router.push(`/snippet/${id}`)
}

async function handleSaved(): Promise<void> {
  formVisible.value = false
  // 新建/编辑可能带出自定义语言或新分类 刷新全局字典让所有页面筛选栏即时更新
  await appStore.refreshMeta()
  fetchList()
}

function openCreate(): void {
  editId.value = undefined
  formVisible.value = true
  appStore.createPending = false
}

// 顶部搜索联动 命中词时清空语言与分类让搜索全局生效
function applySearch(kw: string): void {
  if (kw) {
    query.lang = ""
    query.category = ""
    selectedCategory.value = ""
  }
  query.keyword = kw
  query.current = 1
  fetchList()
}

function clearSearch(): void {
  appStore.searchKeyword = ""
}

watch(
  () => appStore.searchKeyword,
  (kw) => {
    applySearch(kw)
  }
)

watch(
  () => appStore.createPending,
  (pending) => {
    if (pending) {
      openCreate()
    }
  }
)

// 语言友好显示名 未登记的语言原样展示
const LANG_LABELS: Record<string, string> = {
  java: "Java",
  python: "Python",
  frontend: "Frontend"
}

function langLabel(lang: string): string {
  return LANG_LABELS[lang] || lang
}

// 语言列表来自全局字典 与复习页等所有页面保持同一份数据源
const langOptions = computed(() => appStore.langOptions)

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

onMounted(async () => {
  await appStore.refreshMeta()
  if (appStore.searchKeyword) {
    applySearch(appStore.searchKeyword)
  } else {
    fetchList()
  }
  if (appStore.createPending) {
    openCreate()
  }
})
</script>

<style lang="scss" scoped>
.snippet-page {
  display: flex;
  flex-direction: column;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;

  .lang-select {
    width: 160px;
  }

  .category-select {
    width: 240px;
  }

  .search-tag {
    max-width: 240px;
  }
}

.snippet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 20px;
  min-height: 200px;

  // 空库提示横跨整行，避免它被限制在第一张卡片的宽度
  .el-empty {
    grid-column: 1 / -1;
    --el-empty-fill-color-1: #e6f9ee;
    --el-empty-fill-color-4: #cceede;
    --el-empty-fill-color-7: #b2e6d4;
    --el-empty-fill-color-9: #85cebb;
  }
}

.snippet-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 18px;
  box-shadow: var(--cv-shadow);
  padding: 20px;
  cursor: pointer;
  transition: box-shadow 0.2s, transform 0.2s;

  &:hover {
    box-shadow: 0 6px 18px rgba(0, 112, 80, 0.1);
    border-color: var(--el-color-primary-light-7);
    transform: translateY(-2px);
  }

  .card-head {
    display: flex;
    align-items: center;
    gap: 8px;

    .card-title {
      font-weight: 600;
      font-size: 16px;
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .card-desc {
    margin-top: 8px;
    font-size: 14px;
    color: var(--cv-text-secondary);
    min-height: 20px;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 1;
    -webkit-box-orient: vertical;
  }

  .card-preview {
    margin: 12px 0;
    padding: 12px;
    background: var(--cv-bg);
    border-radius: 6px;
    overflow: auto;
    max-height: 160px;
  }

  .card-foot {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 13px;
    color: var(--cv-text-secondary);

    .mastery-rate {
      margin-left: auto;
    }
  }
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0;
}

// 桌面端放大 更宽敞的卡片与间距 移动端保持默认
@media (min-width: 641px) {
  .filter-bar {
    margin-bottom: 20px;
  }

  .snippet-grid {
    grid-template-columns: repeat(auto-fill, minmax(420px, 1fr));
    gap: 24px;
  }

  .snippet-card {
    border-radius: 18px;
    padding: 24px;

    .card-head .card-title {
      font-size: 17px;
    }

    .card-desc {
      margin-top: 10px;
      font-size: 15px;
    }

    .card-preview {
      margin: 14px 0;
      padding: 14px;
      max-height: 200px;
    }

    .card-foot {
      font-size: 14px;
    }
  }
}

@media (max-width: 640px) {
  .filter-bar {
    .category-select {
      width: 150px;
    }

    .lang-group :deep(.el-radio-button__inner) {
      padding: 8px 10px;
    }
  }

  .snippet-grid {
    grid-template-columns: 1fr;
  }

  .pagination-wrap {
    justify-content: center;

    :deep(.el-pagination__total) {
      display: none;
    }
  }
}
</style>
