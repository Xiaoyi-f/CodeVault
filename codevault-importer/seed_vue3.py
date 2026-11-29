import requests

from sources import API_BASE

# Vue3 组合式 API 高频片段 手写种子数据 严格遵循组合式 API 与无分号规范
VUE3_SNIPPETS = [
    {
        "title": "ref 与 reactive 响应式基础",
        "category": "响应式",
        "description": "单值用 ref 对象整体用 reactive 这是组合式 API 的起点",
        "content": 'import { reactive, ref } from "vue"\n\nconst count = ref(0)\nconst user = reactive({ name: "", age: 0 })\n\nfunction increment(): void {\n  count.value += 1\n}\n\nfunction rename(name: string): void {\n  user.name = name\n}',
        "lines": [
            {"lineNo": 1, "note": "从 vue 引入响应式 API"},
            {"lineNo": 3, "note": "单值用 ref 读取与赋值都要 .value"},
            {"lineNo": 4, "note": "对象整体用 reactive 无需 .value"},
            {"lineNo": 7, "note": "修改 ref 必须通过 .value"},
        ],
    },
    {
        "title": "computed 计算属性",
        "category": "响应式",
        "description": "能 computed 不 watch 派生状态用计算属性",
        "content": 'import { computed, ref } from "vue"\n\nconst price = ref(100)\nconst count = ref(3)\n\nconst total = computed(() => price.value * count.value)\n\nconst double = computed({\n  get: () => price.value * 2,\n  set: (val: number) => {\n    price.value = val / 2\n  }\n})',
        "lines": [
            {"lineNo": 5, "note": "只读计算 依赖变化自动重算并缓存"},
            {"lineNo": 7, "note": "可写计算需要同时提供 get 与 set"},
        ],
    },
    {
        "title": "watch 与 watchEffect 侦听",
        "category": "响应式",
        "description": "watch 侦听指定源 watchEffect 自动收集依赖",
        "content": 'import { ref, watch, watchEffect } from "vue"\n\nconst keyword = ref("")\nconst result = ref("")\n\nwatch(keyword, async (value, oldValue) => {\n  result.value = await search(value)\n})\n\nwatchEffect(() => {\n  console.log(keyword.value, result.value)\n})',
        "lines": [
            {"lineNo": 5, "note": "watch 侦听指定源 拿到新旧值"},
            {"lineNo": 6, "note": "异步回调直接写 async"},
            {"lineNo": 9, "note": "watchEffect 自动追踪回调里用到的响应式依赖"},
        ],
    },
    {
        "title": "defineProps 类型化属性",
        "category": "组件通信",
        "description": "子组件用 defineProps 声明入参 类型写在泛型里",
        "content": 'interface Props {\n  title: string\n  count?: number\n}\n\nconst props = defineProps<Props>()\n\nwithDefaults(defineProps<Props>(), {\n  count: 0\n})',
        "lines": [
            {"lineNo": 1, "note": "属性类型用 interface 定义"},
            {"lineNo": 6, "note": "defineProps 泛型写法 编译期校验"},
            {"lineNo": 8, "note": "给可选属性设默认值用 withDefaults"},
        ],
    },
    {
        "title": "defineEmits 类型化事件",
        "category": "组件通信",
        "description": "子组件声明可触发的事件与其参数类型",
        "content": 'const emit = defineEmits<{\n  (e: "update", value: number): void\n  (e: "close"): void\n}>()\n\nfunction handleClick(): void {\n  emit("update", 42)\n  emit("close")\n}',
        "lines": [
            {"lineNo": 1, "note": "泛型里逐条声明事件名与参数类型"},
            {"lineNo": 7, "note": "触发事件 参数类型受约束"},
        ],
    },
    {
        "title": "onMounted 与 onUnmounted 成对",
        "category": "生命周期",
        "description": "初始化与清理必须成对出现 事件监听记得移除",
        "content": 'import { onMounted, onUnmounted } from "vue"\n\nfunction handleResize(): void {\n  console.log("resize")\n}\n\nonMounted(() => {\n  window.addEventListener("resize", handleResize)\n})\n\nonUnmounted(() => {\n  window.removeEventListener("resize", handleResize)\n})',
        "lines": [
            {"lineNo": 8, "note": "挂载后注册监听"},
            {"lineNo": 12, "note": "卸载前移除监听 防止内存泄漏"},
        ],
    },
    {
        "title": "模板 ref 获取 DOM",
        "category": "模板",
        "description": "用 ref 拿到组件或 DOM 实例 变量名与模板 ref 同名",
        "content": '<template>\n  <input ref="inputRef" />\n</template>\n\n<script setup lang="ts">\nimport { onMounted, ref } from "vue"\n\nconst inputRef = ref<HTMLInputElement>()\n\nonMounted(() => {\n  inputRef.value?.focus()\n})\n</script>',
        "lines": [
            {"lineNo": 2, "note": "模板里用 ref 属性绑定"},
            {"lineNo": 7, "note": "脚本里同名 ref 变量接住实例"},
            {"lineNo": 10, "note": "挂载完成后才能访问 用可选链防空"},
        ],
    },
    {
        "title": "provide 与 inject 跨层传值",
        "category": "组件通信",
        "description": "祖先后代传值 避免逐层 props 透传",
        "content": 'import { inject, provide, ref } from "vue"\n\nconst KEY = Symbol("user")\n\nprovide(KEY, ref({ name: "小翊" }))\n\nconst user = inject<ReturnType<typeof provideUser>>(KEY)\n\nfunction provideUser() {\n  return ref({ name: "" })\n}',
        "lines": [
            {"lineNo": 3, "note": "用 Symbol 做注入键 避免字符串冲突"},
            {"lineNo": 5, "note": "祖先 provide 可注入响应式对象"},
            {"lineNo": 7, "note": "后代 inject 拿到同一个引用"},
        ],
    },
    {
        "title": "v-for 列表渲染带 key",
        "category": "模板",
        "description": "列表渲染必须带唯一 key 提升 diff 性能",
        "content": '<template>\n  <ul>\n    <li v-for="item in list" :key="item.id">\n      {{ item.name }}\n    </li>\n  </ul>\n</template>\n\n<script setup lang="ts">\nimport { ref } from "vue"\n\nconst list = ref([\n  { id: 1, name: "Java" },\n  { id: 2, name: "Python" }\n])\n</script>',
        "lines": [
            {"lineNo": 3, "note": "v-for 必须搭配 :key"},
            {"lineNo": 4, "note": "用双花括号输出文本"},
        ],
    },
    {
        "title": "v-model 双向绑定",
        "category": "模板",
        "description": "表单输入与状态双向同步 修饰符可加 lazy 等",
        "content": '<template>\n  <input v-model="keyword" />\n  <input v-model.lazy="keyword" />\n  <input v-model.trim="keyword" />\n</template>\n\n<script setup lang="ts">\nimport { ref } from "vue"\n\nconst keyword = ref("")\n</script>',
        "lines": [
            {"lineNo": 2, "note": "默认 input 事件实时同步"},
            {"lineNo": 3, "note": "lazy 修饰符改为 change 时同步"},
            {"lineNo": 4, "note": "trim 自动去除首尾空格"},
        ],
    },
    {
        "title": "useRouter 与 useRoute",
        "category": "路由",
        "description": "编程式导航用 useRouter 读参数用 useRoute",
        "content": 'import { useRoute, useRouter } from "vue-router"\n\nconst router = useRouter()\nconst route = useRoute()\n\nfunction goDetail(id: number): void {\n  router.push(`/snippet/${id}`)\n}\n\nfunction readId(): string {\n  return String(route.params.id)\n}',
        "lines": [
            {"lineNo": 3, "note": "useRouter 用于跳转"},
            {"lineNo": 4, "note": "useRoute 用于读取当前路由信息"},
            {"lineNo": 7, "note": "params 是响应式对象 直接读"},
        ],
    },
    {
        "title": "Pinia 定义 store",
        "category": "状态管理",
        "description": "函数式 defineStore 定义全局状态 可持久化",
        "content": 'import { defineStore } from "pinia"\n\nexport const useAppStore = defineStore("app", {\n  state: () => ({\n    sidebarCollapsed: false\n  }),\n  actions: {\n    toggleSidebar(): void {\n      this.sidebarCollapsed = !this.sidebarCollapsed\n    }\n  }\n})',
        "lines": [
            {"lineNo": 3, "note": "函数式写法 第一个参数是 store 唯一 id"},
            {"lineNo": 4, "note": "state 用函数返回 避免实例间共享引用"},
            {"lineNo": 7, "note": "actions 里用 this 访问 state"},
        ],
    },
    {
        "title": "组件里解构 store 用 storeToRefs",
        "category": "状态管理",
        "description": "解构 store 状态必须用 storeToRefs 保持响应式",
        "content": 'import { storeToRefs } from "pinia"\nimport { useAppStore } from "@/stores/app"\n\nconst appStore = useAppStore()\nconst { sidebarCollapsed } = storeToRefs(appStore)\n\nfunction toggle(): void {\n  appStore.toggleSidebar()\n}',
        "lines": [
            {"lineNo": 4, "note": "store 实例本身直接解构会丢失响应式"},
            {"lineNo": 5, "note": "storeToRefs 只解构状态 方法仍走 store 调用"},
        ],
    },
    {
        "title": "axios 请求封装双拦截器",
        "category": "请求",
        "description": "create 实例加请求响应拦截器 业务层直接拿 data",
        "content": 'import axios from "axios"\n\nconst service = axios.create({\n  baseURL: import.meta.env.VITE_API_BASE_URL,\n  timeout: 10000\n})\n\nservice.interceptors.response.use(\n  (response) => {\n    const body = response.data\n    if (body.code === 0) {\n      return body.data\n    }\n    return Promise.reject(new Error(body.message))\n  },\n  (error) => Promise.reject(error)\n)\n\nexport function request<T>(config): Promise<T> {\n  return service.request(config) as Promise<T>\n}',
        "lines": [
            {"lineNo": 3, "note": "create 创建独立实例"},
            {"lineNo": 4, "note": "baseURL 从环境变量读 不写死"},
            {"lineNo": 9, "note": "响应拦截器统一解包后端返回体"},
            {"lineNo": 10, "note": "code 为 0 才算成功"},
        ],
    },
    {
        "title": "动态组件 component",
        "category": "组件通信",
        "description": "用 is 属性按状态切换渲染不同组件",
        "content": '<template>\n  <component :is="currentView" />\n</template>\n\n<script setup lang="ts">\nimport { computed, ref } from "vue"\nimport LoginView from "@/views/LoginView.vue"\nimport HomeView from "@/views/HomeView.vue"\n\nconst tab = ref("login")\n\nconst currentView = computed(() => {\n  return tab.value === "login" ? LoginView : HomeView\n})\n</script>',
        "lines": [
            {"lineNo": 2, "note": "component 配合 is 动态渲染"},
            {"lineNo": 12, "note": "computed 返回具体组件对象而非字符串"},
        ],
    },
    {
        "title": "具名插槽与默认插槽",
        "category": "组件通信",
        "description": "父组件通过插槽注入内容 子组件用 slot 承接",
        "content": '<template>\n  <MyCard>\n    <template #header>标题</template>\n    <p>默认插槽内容</p>\n    <template #footer>底部</template>\n  </MyCard>\n</template>',
        "lines": [
            {"lineNo": 3, "note": "#header 是具名插槽的简写"},
            {"lineNo": 4, "note": "不带名字的内容进默认插槽"},
        ],
    },
    {
        "title": "异步组件懒加载",
        "category": "性能优化",
        "description": "路由级懒加载减小首屏体积",
        "content": 'import { createRouter, createWebHistory } from "vue-router"\n\nconst router = createRouter({\n  history: createWebHistory(),\n  routes: [\n    {\n      path: "/dashboard",\n      component: () => import("@/views/dashboard/index.vue")\n    }\n  ]\n})',
        "lines": [
            {"lineNo": 8, "note": "动态 import 实现路由级代码分割"},
        ],
    },
    {
        "title": "Teleport 传送门",
        "category": "组件",
        "description": "把内容渲染到指定 DOM 节点 常用于弹窗",
        "content": '<template>\n  <Teleport to="body">\n    <div class="modal">弹窗内容</div>\n  </Teleport>\n</template>',
        "lines": [
            {"lineNo": 2, "note": "to 指定目标选择器 内容脱离当前层级渲染"},
        ],
    },
    {
        "title": "shallowRef 避免深度代理",
        "category": "性能优化",
        "description": "大对象或图表实例用 shallowRef 跳过深度响应式",
        "content": 'import { shallowRef } from "vue"\nimport type { ECharts } from "echarts/core"\n\nconst chart = shallowRef<ECharts>()\n\nfunction init(el: HTMLDivElement): void {\n  chart.value = createChart(el)\n}',
        "lines": [
            {"lineNo": 4, "note": "图表实例放 shallowRef 避免被深度代理拖慢"},
        ],
    },
    {
        "title": "nextTick 等待 DOM 更新",
        "category": "响应式",
        "description": "状态修改后要操作 DOM 先等 nextTick",
        "content": 'import { nextTick, ref } from "vue"\n\nconst list = ref<string[]>([])\nconst container = ref<HTMLDivElement>()\n\nasync function add(): Promise<void> {\n  list.value.push("item")\n  await nextTick()\n  container.value?.scrollTop = 0\n}',
        "lines": [
            {"lineNo": 8, "note": "先改状态 DOM 尚未更新"},
            {"lineNo": 9, "note": "await nextTick 后 DOM 已渲染完成"},
        ],
    },
    {
        "title": "v-if 与 v-show 区别",
        "category": "模板",
        "description": "v-if 条件性销毁重建 v-show 只是切 display",
        "content": '<template>\n  <div v-if="visible">条件渲染</div>\n  <div v-show="visible">总是渲染</div>\n</template>\n\n<script setup lang="ts">\nimport { ref } from "vue"\n\nconst visible = ref(true)\n</script>',
        "lines": [
            {"lineNo": 2, "note": "v-if 为假时元素不创建 适合不常切换"},
            {"lineNo": 3, "note": "v-show 仅改 display 适合高频切换"},
        ],
    },
    {
        "title": "组合式函数 useXxx",
        "category": "组合式",
        "description": "把可复用逻辑抽成 useXxx 函数 命名以 use 开头",
        "content": 'import { ref } from "vue"\n\nexport function useCounter(initial = 0) {\n  const count = ref(initial)\n\n  function increment(): void {\n    count.value += 1\n  }\n\n  return { count, increment }\n}',
        "lines": [
            {"lineNo": 3, "note": "组合式函数约定 use 前缀"},
            {"lineNo": 4, "note": "内部状态用 ref 保持响应式"},
            {"lineNo": 10, "note": "返回状态与方法供组件使用"},
        ],
    },
    {
        "title": "ECharts 按需引入与销毁",
        "category": "图表",
        "description": "echarts/core 按需引入 卸载时 dispose",
        "content": 'import * as echarts from "echarts/core"\nimport { BarChart } from "echarts/charts"\nimport { GridComponent, TooltipComponent } from "echarts/components"\nimport { CanvasRenderer } from "echarts/renderers"\n\necharts.use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])\n\nonBeforeUnmount(() => {\n  chart.value?.dispose()\n})',
        "lines": [
            {"lineNo": 1, "note": "从 core 引入而非全量 echarts"},
            {"lineNo": 5, "note": "use 注册用到的图表与组件"},
            {"lineNo": 8, "note": "卸载时 dispose 释放实例"},
        ],
    },
    {
        "title": "数组 map 渲染列表",
        "category": "数据处理",
        "description": "数据转视图的常用映射 返回新数组不改变原数组",
        "content": 'import { computed, ref } from "vue"\n\nconst users = ref([\n  { id: 1, name: "a" },\n  { id: 2, name: "b" }\n])\n\nconst names = computed(() => users.value.map((item) => item.name))',
        "lines": [
            {"lineNo": 8, "note": "map 返回新数组 不改原数组"},
        ],
    },
    {
        "title": "条件三元与空值合并",
        "category": "数据处理",
        "description": "?? 处理空值 三元处理分支 避免冗长 if",
        "content": 'const nickname = user.value?.nickname ?? "匿名用户"\n\nconst level = score.value > 90 ? "优秀" : "普通"\n\nconst list = data.value ?? []',
        "lines": [
            {"lineNo": 1, "note": "可选链加空值合并 双重防空"},
            {"lineNo": 3, "note": "三元表达式简洁分支"},
        ],
    },
    {
        "title": "模板事件传参",
        "category": "模板",
        "description": "事件处理器带自定义参数 原生事件放最后",
        "content": '<template>\n  <button @click="handleClick(item.id)">点击</button>\n  <button @click="handleEdit($event, item)">编辑</button>\n</template>\n\n<script setup lang="ts">\nimport { ref } from "vue"\n\nconst item = ref({ id: 1 })\n\nfunction handleClick(id: number): void {\n  console.log(id)\n}\n\nfunction handleEdit(event: MouseEvent, row: { id: number }): void {\n  event.stopPropagation()\n}\n</script>',
        "lines": [
            {"lineNo": 2, "note": "@click 简写 直接传业务参数"},
            {"lineNo": 3, "note": "需要原生事件时用 $event 占位"},
        ],
    },
    {
        "title": "watch 深度监听对象",
        "category": "响应式",
        "description": "监听对象内部变化要开 deep 或用 reactive 源",
        "content": 'import { reactive, watch } from "vue"\n\nconst form = reactive({ name: "", tags: [] as string[] })\n\nwatch(\n  () => form.tags,\n  (tags) => {\n    console.log(tags.length)\n  },\n  { deep: true }\n)',
        "lines": [
            {"lineNo": 6, "note": "用 getter 函数指定监听源"},
            {"lineNo": 10, "note": "数组内部变化需要 deep 才能侦听到"},
        ],
    },
    {
        "title": "props 解构用 toRefs",
        "category": "组件通信",
        "description": "解构 props 会丢响应式 用 toRefs 保住",
        "content": 'import { toRefs } from "vue"\n\ninterface Props {\n  count: number\n}\n\nconst props = defineProps<Props>()\nconst { count } = toRefs(props)\n\nfunction double(): number {\n  return count.value * 2\n}',
        "lines": [
            {"lineNo": 8, "note": "toRefs 解构后仍是 ref"},
            {"lineNo": 11, "note": "读取要用 .value"},
        ],
    },
    {
        "title": "axios 并发请求 Promise.all",
        "category": "请求",
        "description": "无依赖的多个请求并行发出 用 all 汇总",
        "content": 'import { getOverview, getTrend } from "@/api/stat"\n\nasync function loadDashboard(): Promise<void> {\n  const [overview, trend] = await Promise.all([\n    getOverview(),\n    getTrend(30)\n  ])\n}',
        "lines": [
            {"lineNo": 4, "note": "Promise.all 并行请求 结果按序解构"},
        ],
    },
]

def main() -> None:
    """上传 Vue3 种子片段"""
    # 统一补语言标记
    for snippet in VUE3_SNIPPETS:
        snippet["lang"] = "frontend"
    resp = requests.post(
        url=f"{API_BASE}/snippet/import",
        json=VUE3_SNIPPETS,
        headers={"Content-Type": "application/json"},
        timeout=60,
    )
    resp.raise_for_status()
    body = resp.json()
    if body.get("code") != 0:
        print(f"导入失败 {body.get('message')}")
        return
    data = body.get("data", {})
    print(f"Vue3 种子导入完成 新增 {data.get('inserted')} 跳过 {data.get('skipped')}")


if __name__ == "__main__":
    main()
