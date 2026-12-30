// 画商品图用的“颜料”：给一个主体颜色，算出配套的明暗和底色。

/** 接口里的颜色名对应的色值，和后端约定好的，两边要一致 */
export const COLOR_HEX: Record<string, string> = {
  红色: '#C8322B', 酒红: '#7B1E2B', 砖红: '#A8452F', 粉色: '#EFA9B5', 藕粉: '#D9A6A0',
  橙色: '#E8772E', 黄色: '#F2C230', 姜黄: '#C9922B', 绿色: '#3F8F4F', 墨绿: '#23493A',
  薄荷绿: '#A7D8C0', 蓝色: '#2F6FC4', 藏青: '#1F2D50', 天蓝: '#8CC1E8', 紫色: '#7B56B3',
  香芋紫: '#B9A3D0', 棕色: '#7A4E2D', 卡其: '#BFA574', 米白: '#F1EADB', 白色: '#FFFFFF',
  灰色: '#9A9FA5', 黑色: '#22242A',
}

/** 一幅画里能用的颜色 */
export interface Paint {
  /** 底色 */
  bg: string
  /** 主体颜色 */
  main: string
  /** 背光的一侧 */
  shade: string
  /** 受光的一侧 */
  glow: string
  /** 缝线、褶子这类细节线 */
  fold: string
  /** 落在地上的影子 */
  floor: string
}

/** 和商品颜色无关的固定颜色：金属、木头、白纸等 */
export const INK = '#2B2B2E'
export const PAPER = '#FBF8F0'
export const METAL = '#C7CBCF'
export const METAL_DARK = '#989EA5'
export const WOOD = '#D2A671'
export const WOOD_DARK = '#B18550'
export const GOLD = '#D9B25F'
export const LEAF = '#6E9B5B'

function toRgb(hex: string): number[] {
  return [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16))
}

/** 两个颜色按比例混在一起，ratio 是第二个颜色占多少 */
export function mix(a: string, b: string, ratio: number): string {
  const [x, y] = [toRgb(a), toRgb(b)]
  return '#' + x.map((v, i) => Math.round(v + (y[i] - v) * ratio).toString(16).padStart(2, '0')).join('')
}

/** 看起来有多亮，0 最暗 1 最亮。人眼对绿色最敏感，所以三个分量的权重不同 */
export function brightness(hex: string): number {
  const [r, g, b] = toRgb(hex)
  return (r * 0.299 + g * 0.587 + b * 0.114) / 255
}

// 没有颜色的商品：按 id 挑一个柔和的底色，列表里才不会一片全是同一个色
const SOFT_BG = ['#E9E3D3', '#DCE6DF', '#EFE3DC', '#DDE4EA', '#EEE0D2', '#E3E6D3']
// 没有颜色、本身也没有固定颜色的东西（比如收纳盒），主体颜色也按 id 挑
const SOFT_MAIN = ['#7C9A86', '#C4805C', '#6F87A8', '#B98B7E', '#C2A04F', '#7E8C94']

function softBg(main: string): string {
  const light = brightness(main)
  // 白色、米白放在浅底上会看不见，要换深一点的底
  if (light > 0.85) return mix(main, '#A9B3AE', 0.5)
  // 深色的底不能跟着变深，混进去的比例少一点
  return mix(main, '#F6F2E9', light < 0.25 ? 0.86 : 0.78)
}

/**
 * @param color   商品颜色名，没有就是空字符串
 * @param id      商品编号，没有颜色时用它挑色
 * @param natural 这种东西本来的颜色（篮球是橙的、茶叶是绿的），可以没有
 */
export function makePaint(color: string, id: number, natural?: string): Paint {
  const named = COLOR_HEX[color]
  const main = named ?? natural ?? SOFT_MAIN[id % SOFT_MAIN.length]
  const isDark = brightness(main) < 0.25
  const bg = named ? softBg(main) : SOFT_BG[(id * 5 + 1) % SOFT_BG.length]
  return {
    bg,
    main,
    shade: mix(main, '#1B1A18', isDark ? 0.35 : 0.13),
    glow: mix(main, '#FFFFFF', isDark ? 0.14 : 0.28),
    // 深色衣服上的缝线得用浅色才看得见
    fold: isDark ? mix(main, '#FFFFFF', 0.28) : mix(main, '#1B1A18', 0.26),
    floor: mix(bg, '#3A3128', 0.16),
  }
}
