import axios, { type AxiosInstance, type AxiosRequestConfig } from "axios"
import { ElMessage } from "element-plus"

// 后端统一响应体 字段与 BaseResponse 一一对应
export interface BaseResponse<T> {
  code: number
  data: T
  message: string
  description: string
}

const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000
})

// 请求前统一带上登录令牌
service.interceptors.request.use((config) => {
  const token = localStorage.getItem("codevault_token")
  if (token) {
    config.headers.satoken = token
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const body = response.data as BaseResponse<unknown>
    if (body.code === 0) {
      return body.data as never
    }
    // 未登录或登录失效 清空本地态并跳回登录页
    if (body.code === 40100) {
      localStorage.removeItem("codevault_token")
      localStorage.removeItem("codevault_user")
      if (window.location.pathname !== "/login") {
        window.location.href = "/login"
      }
    }
    // description 才是具体错误 message 是通用文案 优先展示具体信息
    ElMessage.error(body.description || body.message || "请求失败")
    return Promise.reject(new Error(body.description || body.message))
  },
  (error) => {
    ElMessage.error(error.message || "网络异常")
    return Promise.reject(error)
  }
)

// 业务层直接拿 data 拦截器已解包响应体
export function request<T>(config: AxiosRequestConfig): Promise<T> {
  return service.request(config) as Promise<T>
}

export default request
