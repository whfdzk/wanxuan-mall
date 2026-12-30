import type { SeckillBoard } from '@/api/types'

const WINDOW = 60

/** "2026-01-05 20:00:03" 或 "20:00:03" → 从零点起第几秒 */
function secondOf(time: string): number {
  const clock = time.includes(' ') ? time.split(' ')[1] : time
  const [hour, minute, second] = clock.slice(0, 8).split(':').map(Number)
  return hour * 3600 + minute * 60 + (second || 0)
}

function clockOf(second: number): string {
  const parts = [Math.floor(second / 3600), Math.floor(second / 60) % 60, second % 60]
  return parts.map((part) => String(part).padStart(2, '0')).join(':')
}

/**
 * 每秒下了多少单，取最近一分钟。
 * 后端按订单统计，没人下单的那一秒不会有数据。空的秒要补成 0，
 * 不然隔了十秒的两根柱子会挨在一起，看着像一直很忙。
 */
export function fillSeconds(points: SeckillBoard['perSecond']): { labels: string[]; values: number[] } {
  if (points.length === 0) return { labels: [], values: [] }
  const counts = new Map(points.map((point) => [secondOf(point.time), point.count]))
  const end = Math.max(...counts.keys())
  const start = Math.max(Math.min(...counts.keys()), end - WINDOW + 1)
  const seconds = Array.from({ length: end - start + 1 }, (_, index) => start + index)
  return { labels: seconds.map(clockOf), values: seconds.map((second) => counts.get(second) ?? 0) }
}
