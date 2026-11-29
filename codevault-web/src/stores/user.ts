import { defineStore } from "pinia"
import type { UserVO } from "@/types/index"

// token 与用户信息存 localStorage 便于请求拦截器与路由守卫直接读取
const TOKEN_KEY = "codevault_token"
const USER_KEY = "codevault_user"

function readToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ""
}

function readUser(): UserVO | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

// 登录用户状态 全局唯一
export const useUserStore = defineStore("user", {
  state: () => ({
    token: readToken(),
    userInfo: readUser()
  }),
  getters: {
    isLogin: (state) => Boolean(state.token)
  },
  actions: {
    setLogin(newToken: string, info: UserVO): void {
      this.token = newToken
      this.userInfo = info
      localStorage.setItem(TOKEN_KEY, newToken)
      localStorage.setItem(USER_KEY, JSON.stringify(info))
    },
    logout(): void {
      this.token = ""
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
