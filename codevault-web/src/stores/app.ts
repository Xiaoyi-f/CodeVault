import { defineStore } from "pinia"
import { listCategories } from "@/api/snippet"
import type { NameValueVO } from "@/types/index"

// 全局界面状态 仅侧边栏折叠持久化 其余为运行时状态
export const useAppStore = defineStore("app", {
  state: () => ({
    sidebarCollapsed: false,
    // 待打开新建弹窗 列表页消费后重置
    createPending: false,
    // 顶部搜索关键词 列表页据此过滤
    searchKeyword: "",
    // 全局片段分类字典 语言/分类筛选的唯一下拉数据源 各页面共享保证同步
    categories: [] as NameValueVO[]
  }),
  getters: {
    // 从分类字典提取语言列表 某语言片段删空后按钮自动消失 所有页面读同一份
    langOptions(state): string[] {
      const set = new Set<string>()
      for (const item of state.categories) {
        const lang = item.name.split("/")[0]
        if (lang) {
          set.add(lang)
        }
      }
      return Array.from(set)
    }
  },
  actions: {
    toggleSidebar(): void {
      this.sidebarCollapsed = !this.sidebarCollapsed
    },
    setCollapsed(value: boolean): void {
      this.sidebarCollapsed = value
    },
    requestCreate(): void {
      this.createPending = true
    },
    setSearchKeyword(keyword: string): void {
      this.searchKeyword = keyword
    },
    // 刷新分类字典 新建/编辑/删除片段后调用 让所有页面的语言与分类即时同步
    async refreshMeta(): Promise<void> {
      this.categories = await listCategories()
    }
  },
  persist: {
    pick: ["sidebarCollapsed"]
  }
})
