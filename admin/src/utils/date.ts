function pad(value: number): string {
  return String(value).padStart(2, '0')
}

/** 转成后端认的写法：2026-01-05 08:30:00 */
export function toTimeText(date: Date): string {
  const day = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
  return `${day} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

/** 不直接写 new Date("2026-01-05 08:30:00")：带空格的写法有的浏览器不认 */
export function parseTime(text: string): Date {
  return new Date(text.slice(0, 19).replace(' ', 'T'))
}

/** 2026-01-05 08:30:00 → 01-05 08:30，表格里够用了 */
export function shortTime(text: string | null | undefined): string {
  return text ? text.slice(5, 16) : '—'
}

/** 带秒：订单时间线、库存流水要看先后 */
export function fullTime(text: string | null | undefined): string {
  return text ? text.slice(0, 19) : '—'
}

/** 今天零点往后数 days 天 */
export function dayStart(days = 0): Date {
  const date = new Date()
  date.setHours(0, 0, 0, 0)
  date.setDate(date.getDate() + days)
  return date
}

export type TimeState = 'COMING' | 'RUNNING' | 'ENDED'

/** 活动和券只存了起止时间，是不是正在进行要自己比一比 */
export function timeState(startAt: string, endAt: string): TimeState {
  const now = toTimeText(new Date())
  // 这种写法的时间从左到右是年月日时分秒，直接比字符串大小就是比先后
  if (now < startAt) return 'COMING'
  return now >= endAt ? 'ENDED' : 'RUNNING'
}
