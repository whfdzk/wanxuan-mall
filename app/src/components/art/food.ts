import { GOLD, INK, LEAF, PAPER, WOOD, WOOD_DARK, mix, type Paint } from './paint'
import { area, box, dot, floor, line, oval, soft } from './shapes'

/** 吃的喝的 */

function almond(x: number, y: number, angle: number, color: string) {
  const dark = mix(color, '#2A1608', 0.3)
  const body = area('M0 -19 Q15 -6 13 7 Q10 18 0 18 Q-10 18 -13 7 Q-15 -6 0 -19Z', color)
  const lines = line('M0 -11 V11 M-6 -4 Q-7 5 -4 11 M6 -4 Q7 5 4 11', dark, 1.8)
  return `<g transform="translate(${x} ${y}) rotate(${angle})">${body}${lines}</g>`
}

function nuts(p: Paint) {
  return [
    floor(100, 168, 64, p.floor),
    // 牛皮纸袋
    area('M58 44 L64 38 L70 44 L76 38 L82 44 L88 38 L94 44 L100 38 L106 44 L112 38 L118 44 L124 38 L130 44 L136 38 L142 44 V156 Q142 164 134 164 H66 Q58 164 58 156Z', p.main),
    area('M124 38 L130 44 L136 38 L142 44 V156 Q142 164 134 164 H122Z', p.shade),
    box(58, 54, 84, 5, 0, p.fold),
    box(72, 72, 56, 40, 20, PAPER),
    almond(88, 93, 50, '#B9753A'),
    almond(111, 91, -40, '#A5652F'),
    // 袋子前面散着几颗，右边一颗腰果
    almond(54, 148, -62, '#B9753A'),
    almond(84, 152, 78, '#C98746'),
    line('M122 156 Q122 138 140 138 Q154 138 154 150', '#EBCB93', 14),
  ].join('')
}

function leaf(x: number, y: number, angle: number, size: number, color: string) {
  const body = area('M0 0 Q14 -16 34 0 Q14 16 0 0Z', color)
  return `<g transform="translate(${x} ${y}) rotate(${angle}) scale(${size})">${body}${line('M2 0 H28', mix(color, '#10240F', 0.35), 1.8)}</g>`
}

function tea(p: Paint) {
  return [
    floor(98, 168, 56, p.floor),
    // 茶叶罐
    box(58, 60, 76, 104, 8, p.main),
    area('M114 60 H126 Q134 60 134 68 V156 Q134 164 126 164 H114Z', p.shade),
    box(54, 38, 84, 26, 7, p.fold),
    box(54, 58, 84, 6, 0, GOLD),
    box(70, 82, 52, 60, 3, PAPER),
    leaf(96, 122, -90, 1.05, LEAF),
    leaf(95, 122, -140, 0.72, '#8DB56F'),
    leaf(97, 122, -40, 0.72, '#8DB56F'),
    line('M80 132 H112', INK, 2),
    // 罐子旁边几片叶子
    leaf(132, 162, -24, 1, LEAF),
    leaf(128, 160, -70, 0.8, '#8DB56F'),
    leaf(38, 164, -10, 0.8, LEAF),
  ].join('')
}

function bean(x: number, y: number, angle: number, scale = 1) {
  const body = oval(0, 0, 14, 10, '#5B3620') + line('M-11 0 Q-4 -5 0 0 T11 0', '#2E1A0E', 2.4) + line('M-6 -6 Q0 -8 5 -6', '#8A5A3A', 1.8)
  return `<g transform="translate(${x} ${y}) rotate(${angle}) scale(${scale})">${body}</g>`
}

function coffee(p: Paint) {
  return [
    floor(100, 170, 62, p.floor),
    area('M60 46 H140 L146 156 Q146 166 136 166 H64 Q54 166 54 156Z', p.main),
    area('M122 46 H140 L146 156 Q146 166 136 166 H124Z', p.shade),
    box(57, 32, 86, 18, 4, p.fold),
    line('M64 41 H136', PAPER, 2.4),
    dot(100, 62, 4, p.fold),
    box(70, 78, 60, 58, 30, PAPER),
    bean(100, 100, -32, 1.35),
    line('M84 122 H116', INK, 2.4),
    bean(46, 160, 20),
    bean(150, 162, -24),
    bean(168, 152, 40, 0.85),
  ].join('')
}

function cookie(p: Paint) {
  const chips = (list: number[][]) => list.map(([x, y, r]) => dot(x, y, r, '#4A2A18')).join('')
  return [
    floor(102, 160, 66, p.floor),
    // 后面一块
    dot(132, 86, 38, p.shade),
    chips([[140, 66, 5], [156, 84, 4], [150, 104, 5], [122, 62, 4]]),
    // 前面一块，咬掉一口
    dot(84, 108, 50, p.main),
    `<circle cx="84" cy="108" r="43" fill="${p.glow}"/>`,
    dot(124, 146, 15, p.bg),
    dot(134, 130, 10, p.bg),
    dot(110, 158, 9, p.bg),
    chips([[66, 88, 6], [92, 78, 5], [108, 98, 6], [80, 112, 6.5], [56, 116, 5], [70, 138, 6], [98, 126, 5]]),
    line('M60 100 L64 103 M94 98 L97 95 M88 142 L92 143 M112 114 L115 112', p.fold, 2.4),
    dot(136, 156, 2.6, p.main),
    dot(146, 150, 2, p.main),
    dot(128, 162, 1.8, p.main),
  ].join('')
}

function honey(p: Paint) {
  return [
    floor(96, 170, 54, p.floor),
    // 搅蜜棒
    line('M116 74 L158 22', WOOD_DARK, 6),
    area('M48 78 Q48 66 60 66 H128 Q140 66 140 78 V152 Q140 168 124 168 H64 Q48 168 48 152Z', '#FFF6DC'),
    area('M54 86 H134 V150 Q134 162 122 162 H66 Q54 162 54 150Z', p.main),
    area('M116 86 H134 V150 Q134 162 122 162 H112 Q120 124 116 86Z', p.shade),
    box(52, 50, 84, 18, 6, WOOD),
    line('M58 59 H130', WOOD_DARK, 2),
    // 六边形的标签，里面一只小蜜蜂
    soft('M94 94 L118 107 V133 L94 146 L70 133 V107Z', PAPER, 4),
    oval(94, 122, 14, 10, GOLD),
    line('M90 113 V131 M98 113 V131', INK, 3.4),
    oval(88, 109, 7, 4.5, '#CFE3EE'),
    oval(100, 109, 7, 4.5, '#CFE3EE'),
    dot(109, 120, 3.4, INK),
    line('M62 94 V120', p.glow, 4),
  ].join('')
}

export const food = {
  nuts: { name: '坚果', draw: nuts, natural: '#C08A54' },
  tea: { name: '茶叶', draw: tea, natural: '#3F6B4A' },
  coffee: { name: '咖啡', draw: coffee, natural: '#8C4A34' },
  cookie: { name: '饼干', draw: cookie, natural: '#D49A56' },
  honey: { name: '蜂蜜', draw: honey, natural: '#EFA92C' },
}
