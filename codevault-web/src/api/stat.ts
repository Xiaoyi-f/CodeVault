import request from "@/utils/request"
import type { DayCountVO, StatOverviewVO } from "@/types/index"

// 看板概览
export function getOverview(): Promise<StatOverviewVO> {
  return request({ url: "/stat/overview", method: "GET" })
}

// 学习曲线
export function getTrend(days: number): Promise<DayCountVO[]> {
  return request({ url: "/stat/trend", method: "GET", params: { days } })
}
