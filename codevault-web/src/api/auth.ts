import request from "@/utils/request"
import type { LoginVO, UserVO } from "@/types/index"

// 登录入参
export interface AuthPayload {
  email: string
  password: string
}

// 图片答案只存在于表单，接口仅提供标识和图片
export interface CaptchaVO {
  captchaId: string
  image: string
}

// 发送回执的时间单位为秒
export interface EmailCodeVO {
  verificationId: string
  retryAfter: number
  expiresIn: number
}

// 重新获取图片时避免复用旧的浏览器缓存
export function getCaptcha(): Promise<CaptchaVO> {
  return request({ url: "/auth/captcha", method: "GET" })
}

// 发信请求不携带账号密码
export function sendEmailCode(data: {
  email: string
  captchaId: string
  captchaCode: string
}, purpose: "register" | "reset" = "register"): Promise<EmailCodeVO> {
  return request({
    url: purpose === "reset" ? "/auth/password-reset/email-code" : "/auth/email-code",
    method: "POST",
    data,
    timeout: 30000 // 为 SMTP 握手和邮件投递预留 30 秒
  })
}

// 重置后需要重新登录，接口不返回令牌
export function resetPassword(data: {
  email: string
  verificationId: string
  emailCode: string
  newPassword: string
}): Promise<void> {
  return request({ url: "/auth/password-reset", method: "POST", data })
}

// 注册 成功后直接登录
export function register(data: AuthPayload & { verificationId: string, emailCode: string }): Promise<LoginVO> {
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
