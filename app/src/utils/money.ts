/** 分转元。后端用“分”存整数，是因为小数相加会有误差；只在显示的这一刻才换成元 */
export function yuan(fen: number | null | undefined): string {
  if (fen === null || fen === undefined) return '--'
  return fen % 100 === 0 ? String(fen / 100) : (fen / 100).toFixed(2)
}

/** 小票上的金额统一写两位小数，一列才对得齐 */
export function yuan2(fen: number): string {
  return (fen / 100).toFixed(2)
}

/** 销量大了就写“1.2万” */
export function salesText(count: number): string {
  return count >= 10000 ? `${(count / 10000).toFixed(1).replace('.0', '')}万` : String(count)
}
