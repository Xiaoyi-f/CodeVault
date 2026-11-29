import request from "@/utils/request"
import type {
  ImportResultVO,
  LineNoteItem,
  NameValueVO,
  PageResult,
  SnippetDetailVO,
  SnippetQuery,
  SnippetSaveDTO,
  SnippetVO
} from "@/types/index"

// 分页查询片段
export function pageSnippet(params: SnippetQuery): Promise<PageResult<SnippetVO>> {
  return request({ url: "/snippet/page", method: "GET", params })
}

// 片段详情
export function getSnippetDetail(id: number): Promise<SnippetDetailVO> {
  return request({ url: `/snippet/${id}`, method: "GET" })
}

// 新增片段
export function saveSnippet(data: SnippetSaveDTO): Promise<number> {
  return request({ url: "/snippet", method: "POST", data })
}

// 修改片段
export function updateSnippet(data: SnippetSaveDTO): Promise<void> {
  return request({ url: "/snippet", method: "PUT", data })
}

// 删除片段
export function removeSnippet(id: number): Promise<void> {
  return request({ url: `/snippet/${id}`, method: "DELETE" })
}

// 收藏切换
export function toggleFavorite(id: number): Promise<number> {
  return request({ url: `/snippet/${id}/favorite`, method: "PUT" })
}

// 设置掌握度
export function updateMastery(id: number, mastery: number): Promise<void> {
  return request({ url: `/snippet/${id}/mastery`, method: "PUT", params: { mastery } })
}

// 单独保存行注解
export function saveLines(id: number, lines: LineNoteItem[]): Promise<void> {
  return request({ url: `/snippet/${id}/lines`, method: "PUT", data: lines })
}

// 全部分类
export function listCategories(): Promise<NameValueVO[]> {
  return request({ url: "/snippet/meta/categories", method: "GET" })
}

// 标签云
export function listTags(): Promise<NameValueVO[]> {
  return request({ url: "/snippet/meta/tags", method: "GET" })
}

// 批量导入
export function importSnippets(data: SnippetSaveDTO[]): Promise<ImportResultVO> {
  return request({ url: "/snippet/import", method: "POST", data })
}
