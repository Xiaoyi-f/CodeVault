import request from "@/utils/request"
import type { NameValueVO, SnippetVO } from "@/types/index"

// 关键词速查
export function quickSearch(keyword: string, limit: number): Promise<SnippetVO[]> {
  return request({ url: "/search/quick", method: "GET", params: { keyword, limit } })
}

// 热门搜索词
export function hotKeywords(limit: number): Promise<NameValueVO[]> {
  return request({ url: "/search/hot", method: "GET", params: { limit } })
}
