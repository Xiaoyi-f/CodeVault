// 全局类型定义 与后端出参字段一一对应

export interface SnippetVO {
  id: number
  title: string
  lang: string
  category: string
  description: string
  preview: string
  content?: string
  lineCount: number
  tags: string
  source: string
  sourceUrl: string
  favorite: number
  mastery: number
  reviewCount: number
  viewCount: number
  noteCount: number
  lastReviewAt: string
  nextReviewAt: string
  createdAt: string
}

export interface LineNoteVO {
  lineNo: number
  note: string
}

export interface SnippetDetailVO extends SnippetVO {
  content: string
  lines: LineNoteVO[]
}

export interface LineNoteItem {
  lineNo: number
  note: string
}

export interface SnippetSaveDTO {
  id?: number
  title: string
  lang: string
  category: string
  description?: string
  content: string
  tags?: string
  source?: string
  sourceUrl?: string
  lines: LineNoteItem[]
}

export interface SnippetQuery {
  current: number
  size: number
  lang?: string
  category?: string
  keyword?: string
  tag?: string
  favorite?: string
  masteryMax?: number
  onlyDue?: boolean
  mastered?: boolean
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface NameValueVO {
  name: string
  value: number
}

export interface StatOverviewVO {
  totalCount: number
  masteredCount: number
  dueCount: number
  reviewedToday: number
  streakDays: number
  masteryAvg: number
  langDist: NameValueVO[]
  masteryDist: NameValueVO[]
}

export interface DayCountVO {
  day: string
  count: number
}

export interface ImportResultVO {
  total: number
  inserted: number
  skipped: number
}

export interface UserVO {
  id: number
  username: string
  createdAt: string
}

export interface LoginVO {
  token: string
  user: UserVO
}
