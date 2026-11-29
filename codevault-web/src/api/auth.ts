import request from "@/utils/request"
import type { LoginVO, UserVO } from "@/types/index"

// 登录入参
export interface AuthPayload {
  username: string
  password: string
}

// 注册 成功后直接登录
export function register(data: AuthPayload): Promise<LoginVO> {
  return request({ url: "/auth/register", method: "POST", data })
}

// 登录
export function login(data: AuthPayload): Promise<LoginVO> {
  return request({ url: "/auth/login", method: "POST", data })
}

// 登出
export function logout(): Promise<void> {
  return request({ url: "/auth/logout", method: "POST" })
}

// 当前登录用户
export function getMe(): Promise<UserVO> {
  return request({ url: "/auth/me", method: "GET" })
}
