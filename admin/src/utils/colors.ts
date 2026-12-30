/** 商品颜色名和色值，和接口说明里的一致 */
export const COLORS: Record<string, string> = {
  红色: '#C8322B',
  酒红: '#7B1E2B',
  砖红: '#A8452F',
  粉色: '#EFA9B5',
  藕粉: '#D9A6A0',
  橙色: '#E8772E',
  黄色: '#F2C230',
  姜黄: '#C9922B',
  绿色: '#3F8F4F',
  墨绿: '#23493A',
  薄荷绿: '#A7D8C0',
  蓝色: '#2F6FC4',
  藏青: '#1F2D50',
  天蓝: '#8CC1E8',
  紫色: '#7B56B3',
  香芋紫: '#B9A3D0',
  棕色: '#7A4E2D',
  卡其: '#BFA574',
  米白: '#F1EADB',
  白色: '#FFFFFF',
  灰色: '#9A9FA5',
  黑色: '#22242A',
}

/** 没有颜色的商品（比如坚果）按 id 从这里挑一个，同一件每次都是同一个颜色 */
const SOFT = ['#B98B5E', '#8FA68E', '#C98F7A', '#8D9DB5', '#C2A85C', '#A89078']

export function artColor(name: string, id: number): string {
  return COLORS[name] ?? SOFT[Math.abs(id) % SOFT.length]
}

/** 往白色里兑一点这个颜色，当商品图的底色 */
export function tint(hex: string, strength = 0.16): string {
  const channels = [1, 3, 5].map((start) => {
    const value = Number.parseInt(hex.slice(start, start + 2), 16)
    return Math.round(255 - (255 - value) * strength)
  })
  return `rgb(${channels.join(' ')})`
}

/** 白色、米白这样的浅色画在浅底上看不清，要换深一点的底 */
export function isPale(hex: string): boolean {
  const [r, g, b] = [1, 3, 5].map((start) => Number.parseInt(hex.slice(start, start + 2), 16))
  return r * 0.3 + g * 0.6 + b * 0.1 > 225
}
