import { createRouter, createWebHistory } from "vue-router"

// 路由表 布局壳下挂四个页面 登录页独立在外
const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/login",
      name: "Login",
      component: () => import("@/views/auth/index.vue"),
      meta: { title: "登录" }
    },
    {
      path: "/",
      component: () => import("@/layout/AppLayout.vue"),
      redirect: "/snippet",
      children: [
        {
          path: "snippet",
          name: "SnippetList",
          component: () => import("@/views/snippet/index.vue"),
          meta: { title: "速查库" }
        },
        {
          path: "snippet/:id",
          name: "SnippetDetail",
          component: () => import("@/views/snippet/detail.vue"),
          meta: { title: "片段详情" }
        },
        {
          path: "review",
          name: "Review",
          component: () => import("@/views/review/index.vue"),
          meta: { title: "复习" }
        },
        {
          path: "dashboard",
          name: "Dashboard",
          component: () => import("@/views/dashboard/index.vue"),
          meta: { title: "看板" }
        }
      ]
    }
  ]
})

// 登录校验 未登录跳登录页 已登录访问登录页跳回速查库
router.beforeEach((to) => {
  const token = localStorage.getItem("codevault_token")
  if (to.path !== "/login" && !token) {
    return { path: "/login", query: { redirect: to.fullPath } }
  }
  if (to.path === "/login" && token) {
    return { path: "/snippet" }
  }
  return true
})

router.afterEach((to) => {
  const title = to.meta.title as string | undefined
  document.title = title ? `${title} · CodeVault` : "CodeVault"
})

export default router
