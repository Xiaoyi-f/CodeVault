<template>
  <el-container class="app-layout">
    <el-aside :width="appStore.sidebarCollapsed ? '64px' : '220px'" class="app-aside">
      <div class="logo">
        <img src="/favicon.svg" class="logo-mark" alt="CodeVault" />
        <span v-if="!appStore.sidebarCollapsed" class="logo-text">CodeVault 码仓</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="appStore.sidebarCollapsed"
        :collapse-transition="false"
        router
        class="app-menu"
      >
        <el-menu-item index="/snippet">
          <el-icon><Collection /></el-icon>
          <template #title>速查库</template>
        </el-menu-item>
        <el-menu-item index="/review">
          <el-icon><Notebook /></el-icon>
          <template #title>复习</template>
        </el-menu-item>
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>看板</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="app-header">
        <el-icon class="collapse-btn" @click="appStore.toggleSidebar">
          <Expand v-if="appStore.sidebarCollapsed" />
          <Fold v-else />
        </el-icon>

        <!-- 顶部内联搜索 输入即搜 下拉出结果与历史 -->
        <div ref="searchBoxRef" class="search-box">
          <el-input
            ref="searchInputRef"
            v-model="keyword"
            placeholder="搜索"
            clearable
            @focus="onSearchFocus"
            @input="handleSearchInput"
            @clear="handleSearchClear"
            @keydown.enter="handleEnter"
            @keydown.esc="closePanel"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <span v-show="!keyword" class="search-kbd">Ctrl K</span>

          <transition name="el-fade-in">
            <div v-if="panelVisible" class="search-panel">
              <!-- 空关键词时展示历史 -->
              <template v-if="!keyword.trim()">
                <div v-if="history.length" class="panel-section">
                  <div class="panel-title">
                    <span>搜索历史</span>
                    <el-button link type="danger" size="small" @click="clearHistory">
                      清空
                    </el-button>
                  </div>
                  <div
                    v-for="(item, index) in history"
                    :key="item"
                    class="history-item"
                    @click="applyHistory(item)"
                  >
                    <el-icon class="history-clock"><Clock /></el-icon>
                    <span class="history-text">{{ item }}</span>
                    <el-icon class="history-del" @click.stop="removeHistory(index)">
                      <Close />
                    </el-icon>
                  </div>
                </div>
                <div v-else class="panel-empty">输入关键词开始搜索</div>
              </template>

              <!-- 有关键词时展示结果 -->
              <template v-else>
                <div v-loading="searchLoading" class="panel-results">
                  <div v-if="results.length === 0" class="panel-empty">没有匹配的片段</div>
                  <div
                    v-for="item in results"
                    :key="item.id"
                    class="search-item"
                    @click="goDetail(item.id)"
                  >
                    <el-tag :type="langType(item.lang)" size="small">{{ item.lang }}</el-tag>
                    <span class="search-item-title">{{ item.title }}</span>
                    <span class="search-item-category">{{ item.category }}</span>
                  </div>
                </div>
              </template>
            </div>
          </transition>
        </div>

        <el-button type="primary" class="new-btn" @click="goCreate">
          <el-icon><Plus /></el-icon>
          新建
        </el-button>

        <div class="user-box">
          <el-icon class="user-icon"><User /></el-icon>
          <span class="user-name" :title="userStore.userInfo?.email">{{ userStore.userInfo?.email ?? "用户" }}</span>
          <el-button link class="logout-btn" @click="handleLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from "vue"
import { useRoute, useRouter } from "vue-router"
import { debounce } from "lodash-es"
import { ElMessageBox } from "element-plus"
import { quickSearch } from "@/api/search"
import { logout as logoutApi } from "@/api/auth"
import { useAppStore } from "@/stores/app"
import { useUserStore } from "@/stores/user"
import type { SnippetVO } from "@/types/index"

const appStore = useAppStore()
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => {
  if (route.path.startsWith("/snippet")) {
    return "/snippet"
  }
  return route.path
})

// 搜索状态
const searchBoxRef = ref<HTMLDivElement>()
const searchInputRef = ref()
const keyword = ref("")
const panelVisible = ref(false)
const results = ref<SnippetVO[]>([])
const searchLoading = ref(false)

// 搜索历史 存 localStorage 最多 3 条
const HISTORY_KEY = "codevault_search_history"
const history = ref<string[]>([])

function loadHistory(): void {
  try {
    const raw = localStorage.getItem(HISTORY_KEY)
    history.value = raw ? JSON.parse(raw) : []
  } catch {
    history.value = []
  }
}

function persistHistory(): void {
  localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value))
}

function addHistory(text: string): void {
  const kw = text.trim()
  if (!kw) {
    return
  }
  history.value = [kw, ...history.value.filter((item) => item !== kw)].slice(0, 3)
  persistHistory()
}

function removeHistory(index: number): void {
  history.value.splice(index, 1)
  persistHistory()
}

function clearHistory(): void {
  history.value = []
  persistHistory()
}

// 实际搜索 与输入框解耦 供历史点击直接复用
async function doSearch(kw: string): Promise<void> {
  if (!kw) {
    results.value = []
    return
  }
  searchLoading.value = true
  try {
    results.value = await quickSearch(kw, 20)
  } finally {
    searchLoading.value = false
  }
}

// 输入防抖 300ms 后搜索
const handleSearchInput = debounce((value: string) => {
  panelVisible.value = true
  doSearch(String(value || "").trim())
}, 300)

function onSearchFocus(): void {
  panelVisible.value = true
}

function closePanel(): void {
  panelVisible.value = false
}

// 回车确认搜索 同步到列表页 命中词清空语言筛选让搜索全局生效
function handleEnter(): void {
  const kw = keyword.value.trim()
  addHistory(kw)
  closePanel()
  appStore.setSearchKeyword(kw)
  if (route.path !== "/snippet") {
    router.push("/snippet")
  }
}

// 清空输入 同步清空列表搜索
function handleSearchClear(): void {
  appStore.setSearchKeyword("")
}

function applyHistory(item: string): void {
  keyword.value = item
  panelVisible.value = true
  doSearch(item)
}

function goDetail(id: number): void {
  addHistory(keyword.value)
  closePanel()
  keyword.value = ""
  results.value = []
  router.push(`/snippet/${id}`)
}

async function goCreate(): Promise<void> {
  if (route.path !== "/snippet") {
    await router.push("/snippet")
  }
  appStore.requestCreate()
}

// 退出登录 清本地态并回登录页
async function handleLogout(): Promise<void> {
  await ElMessageBox.confirm("确定退出登录吗", "退出确认", {
    type: "warning",
    confirmButtonText: "退出",
    cancelButtonText: "取消"
  })
  try {
    await logoutApi()
  } catch {
    // 登录态已失效也会走到这里 直接清本地态
  }
  userStore.logout()
  router.push("/login")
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

// Ctrl K 聚焦搜索框
function handleKeydown(event: KeyboardEvent): void {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
    event.preventDefault()
    panelVisible.value = true
    searchInputRef.value?.focus()
  }
}

// 点击搜索区外部关闭下拉
function handleDocumentClick(event: MouseEvent): void {
  if (searchBoxRef.value && !searchBoxRef.value.contains(event.target as Node)) {
    closePanel()
  }
}

// 移动端自动折叠侧边栏 窄屏默认收起给主内容让位
function handleResize(): void {
  if (window.innerWidth <= 640) {
    appStore.setCollapsed(true)
  }
}

onMounted(() => {
  loadHistory()
  handleResize()
  // 预热全局分类字典 保证任意页面首次进入时语言/分类数据就绪
  appStore.refreshMeta()
  window.addEventListener("keydown", handleKeydown)
  window.addEventListener("resize", handleResize)
  document.addEventListener("click", handleDocumentClick)
})

onUnmounted(() => {
  window.removeEventListener("keydown", handleKeydown)
  window.removeEventListener("resize", handleResize)
  document.removeEventListener("click", handleDocumentClick)
})
</script>

<style lang="scss" scoped>
.app-layout {
  min-height: 100vh;
}

.app-aside {
  position: sticky;
  top: 0;
  height: 100vh;
  align-self: flex-start;
  flex-shrink: 0;
  background: var(--cv-panel);
  border-right: 1px solid var(--cv-border);
  transition: width 0.2s;
}

.logo {
  display: flex;
  align-items: center;
  height: 60px;
  padding: 0 16px;
  gap: 10px;
  border-bottom: 1px solid var(--cv-border);

  .logo-mark {
    width: 32px;
    height: 32px;
    flex-shrink: 0;
  }

  .logo-text {
    font-weight: 700;
    font-size: 15px;
    white-space: nowrap;
  }
}

.app-menu {
  border-right: none;
  padding-top: 14px;

  :deep(.el-menu-item) {
    height: 46px;
    margin: 4px 8px;
    border-radius: 12px;
  }

  :deep(.el-menu-item.is-active) {
    background: var(--cv-mint);
    font-weight: 600;
  }

  &.el-menu--collapse :deep(.el-menu-item) {
    margin-inline: 0;
  }
}

.app-header {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 16px;
  background: var(--cv-panel);
  border-bottom: 1px solid var(--cv-border);
  height: 60px;
  padding: 0 20px;

  .collapse-btn {
    font-size: 20px;
    cursor: pointer;
    color: var(--cv-text-secondary);
  }

  .search-box {
    position: relative;
    flex: 1;
    max-width: 560px;

    .search-kbd {
      position: absolute;
      right: 10px;
      top: 50%;
      transform: translateY(-50%);
      font-size: 12px;
      color: var(--cv-text-secondary);
      background: var(--cv-bg);
      padding: 2px 6px;
      border-radius: 4px;
      pointer-events: none;
    }
  }

  .new-btn {
    margin-left: auto;
  }

  .user-box {
    display: flex;
    align-items: center;
    gap: 6px;
    padding-left: 16px;
    border-left: 1px solid var(--cv-border);

    .user-icon {
      color: var(--cv-text-secondary);
    }

    .user-name {
      max-width: min(18vw, 240px);
      white-space: nowrap;
      text-overflow: ellipsis;
      overflow: hidden;
      font-size: 14px;
      font-weight: 500;
    }

    .logout-btn {
      font-size: 13px;
      color: var(--cv-text-secondary);
    }
  }
}

.app-main {
  padding: 28px;
  overflow: visible;
}

.search-panel {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  right: 0;
  z-index: 3000;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 10px;
  box-shadow: var(--cv-shadow);
  max-height: 420px;
  overflow: auto;
}

.panel-section {
  padding: 8px;
}

.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 8px 8px;
  font-size: 12px;
  color: var(--cv-text-secondary);
}

.history-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 8px;
  cursor: pointer;

  &:hover {
    background: var(--cv-bg);

    .history-del {
      opacity: 1;
    }
  }

  .history-clock {
    color: var(--cv-text-secondary);
  }

  .history-text {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
  }

  .history-del {
    color: var(--cv-text-secondary);
    opacity: 0;
    transition: opacity 0.2s;

    &:hover {
      color: #f56c6c;
    }
  }
}

.panel-empty {
  padding: 28px;
  text-align: center;
  color: var(--cv-text-secondary);
  font-size: 13px;
}

.panel-results {
  min-height: 60px;
}

.search-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;

  &:hover {
    background: var(--cv-bg);
  }

  .search-item-title {
    font-weight: 500;
  }

  .search-item-category {
    margin-left: auto;
    font-size: 12px;
    color: var(--cv-text-secondary);
  }
}

@media (max-width: 640px) {
  .app-header {
    gap: 8px;
    padding: 0 12px;

    .search-kbd {
      display: none;
    }

    .new-btn {
      padding: 8px 10px;
    }

    .user-box {
      padding-left: 8px;

      .user-name {
        display: none;
      }
    }
  }

  .app-main {
    padding: 12px;
  }
}
</style>
