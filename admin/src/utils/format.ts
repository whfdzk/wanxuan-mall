// 后端金额一律是“分”，只在显示和输入这两头换算成元，中间全程用整数，不会有小数误差

export function money(fen: number): string {
  return (fen / 100).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 价签上地方小，整元就不带小数 */
export function moneyShort(fen: number): string {
  return fen % 100 === 0 ? (fen / 100).toLocaleString('zh-CN') : money(fen)
}

/** 四舍五入是必须的：19.9 * 100 在电脑里等于 1989.9999999999998 */
export function yuanToFen(yuan: number): number {
  return Math.round(yuan * 100)
}

export function count(value: number): string {
  return value.toLocaleString('zh-CN')
}

/** 85 → “8.5 折”，90 → “9 折” */
export function rateText(rate: number): string {
  return `${rate / 10} 折`
}

export function fileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}
