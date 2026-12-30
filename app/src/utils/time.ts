/** 把 "2026-01-05 08:30:00" 变成时间戳。中间的空格要换成 T，有的浏览器才认 */
export function parseTime(text: string): number {
  return new Date(text.replace(' ', 'T')).getTime()
}

const two = (n: number) => String(n).padStart(2, '0')

/** "2026-01-05 08:30:00" → "01-05 08:30" */
export function shortTime(text: string | null | undefined): string {
  return text ? text.slice(5, 16) : ''
}

/** "2026-01-05 08:30:00" → "2026.01.05" */
export function dayText(text: string | null | undefined): string {
  return text ? text.slice(0, 10).replace(/-/g, '.') : ''
}

/** 剩余秒数拆成时、分、秒三段，都补足两位 */
export function splitSeconds(total: number): [string, string, string] {
  return [two(Math.floor(total / 3600)), two(Math.floor((total % 3600) / 60)), two(total % 60)]
}

/** 剩余秒数写成 "14:59"，超过一小时写成 "1:05:09" */
export function clockText(total: number): string {
  const [h, m, s] = splitSeconds(total)
  return total >= 3600 ? `${Number(h)}:${m}:${s}` : `${m}:${s}`
}
