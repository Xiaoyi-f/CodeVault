import request from "@/utils/request"
import type { SnippetVO } from "@/types/index"

// 今日待复习
export function listDue(limit: number): Promise<SnippetVO[]> {
  return request({ url: "/review/due", method: "GET", params: { limit } })
}

// 全部可复习候选 掌握度未满
export function listCandidates(limit: number): Promise<SnippetVO[]> {
  return request({ url: "/review/candidates", method: "GET", params: { limit } })
}

// 提交复习结果
export function submitReview(snippetId: number, result: string, costSeconds: number): Promise<number> {
  return request({ url: "/review/submit", method: "POST", data: { snippetId, result, costSeconds } })
}
