import { GOLD, INK, LEAF, METAL, METAL_DARK, PAPER, WOOD_DARK, type Paint } from './paint'
import { area, box, dot, floor, line, oval, soft, turn } from './shapes'

/** 母婴玩具 */

function blocks(p: Paint) {
  // 一块积木：正面加右边一条暗面
  const cube = (x: number, y: number, face: string, side: string) => box(x, y, 46, 46, 5, face) + area(`M${x + 38} ${y} H${x + 41} Q${x + 46} ${y} ${x + 46} ${y + 5} V${y + 41} Q${x + 46} ${y + 46} ${x + 41} ${y + 46} H${x + 38}Z`, side)
  return [
    floor(100, 170, 74, p.floor),
    cube(28, 120, p.main, p.shade),
    cube(77, 120, GOLD, '#BE963F'),
    cube(126, 120, '#6C9BC4', '#527FA6'),
    cube(52, 72, '#D9694F', '#B9523A'),
    cube(101, 72, LEAF, '#557D45'),
    // 顶上一个三角屋顶
    soft('M100 28 L126 66 H74Z', p.main, 5),
    area('M100 26 L129 68 H108Z', p.shade),
    dot(47, 143, 10, PAPER),
    box(88, 133, 20, 20, 2, PAPER),
    area('M145 132 L156 152 H134Z', PAPER),
    line('M66 95 H82 M74 87 V103', PAPER, 6),
    dot(120, 95, 9, PAPER),
    dot(120, 95, 4, LEAF),
  ].join('')
}

function plush(p: Paint) {
  return [
    floor(100, 174, 52, p.floor),
    // 耳朵
    dot(66, 46, 17, p.main),
    dot(134, 46, 17, p.main),
    dot(66, 46, 9, p.glow),
    dot(134, 46, 9, p.glow),
    // 手和脚
    turn(28, 58, 118, oval(56, 118, 13, 24, p.shade)),
    turn(-28, 142, 118, oval(144, 118, 13, 24, p.shade)),
    oval(100, 132, 41, 38, p.main),
    oval(100, 136, 25, 25, p.glow),
    oval(70, 160, 18, 15, p.shade),
    oval(130, 160, 18, 15, p.shade),
    oval(70, 161, 9, 8, p.glow),
    oval(130, 161, 9, 8, p.glow),
    // 头
    oval(100, 72, 44, 38, p.main),
    oval(100, 84, 20, 15, PAPER),
    // 眼睛垫一圈浅色，黑色的熊才看得见眼睛
    dot(82, 66, 7.5, PAPER),
    dot(118, 66, 7.5, PAPER),
    dot(82, 66, 4.6, INK),
    dot(118, 66, 4.6, INK),
    oval(100, 78, 6.5, 4.5, INK),
    line('M100 82 V87 M93 90 Q100 95 107 90', INK, 2.2),
    // 蝴蝶结
    area('M100 110 L80 100 V120Z M100 110 L120 100 V120Z', '#D9534A'),
    dot(100, 110, 5, '#B53F38'),
  ].join('')
}

function picturebook(p: Paint) {
  return [
    floor(100, 158, 76, p.floor),
    // 封面露出来的边
    soft('M22 58 L100 70 L178 58 V146 L100 156 L22 146Z', p.main, 6),
    area('M28 54 Q66 48 100 66 V150 Q66 134 28 140Z', PAPER),
    area('M172 54 Q134 48 100 66 V150 Q134 134 172 140Z', '#FFFFFF'),
    area('M100 66 Q92 60 84 58 V141 Q92 144 100 150Z', '#E9E3D3'),
    // 左页：太阳和小山
    dot(48, 74, 9, GOLD),
    area('M34 122 Q50 92 64 110 Q72 96 82 114 V126 Q58 118 34 124Z', LEAF),
    // 右页：小房子和两行字
    area('M136 62 L156 76 H116Z', '#D9694F'),
    area('M121 76 H151 V98 H121Z', '#A9CDE3'),
    box(132, 84, 9, 14, 1, INK),
    line('M114 110 Q136 104 160 107 M114 120 Q134 114 150 116', METAL_DARK, 3),
  ].join('')
}

function stroller(p: Paint) {
  const wheel = (x: number, r: number) => dot(x, 158, r, INK) + dot(x, 158, r - 6, METAL) + dot(x, 158, 3, INK)
  return [
    floor(98, 174, 66, p.floor),
    line('M140 100 L168 52 M168 52 L184 56', METAL_DARK, 6),
    line('M172 51 L186 55', INK, 9),
    line('M66 124 L128 156 M128 122 L62 156', METAL_DARK, 6),
    // 睡篮
    area('M38 92 H146 Q144 132 108 134 H76 Q42 132 38 92Z', p.main),
    area('M146 92 Q144 132 108 134 H96 Q124 124 126 92Z', p.shade),
    // 能收起来的顶篷，分成三瓣
    area('M92 92 L40 88 Q38 40 92 34Z', p.glow),
    area('M92 92 L92 34 Q58 38 54 60 Z', p.main),
    area('M92 92 L92 34 Q76 36 72 48Z', p.shade),
    line('M36 91 H148', p.fold, 5),
    box(100, 84, 34, 10, 5, PAPER),
    wheel(62, 16),
    wheel(130, 16),
  ].join('')
}

export const kids = {
  blocks: { name: '积木', draw: blocks },
  plush: { name: '毛绒玩具', draw: plush, natural: '#C79A6B' },
  picturebook: { name: '绘本', draw: picturebook },
  stroller: { name: '婴儿推车', draw: stroller },
}

/** 运动户外 */

function yogamat(p: Paint) {
  return [
    floor(100, 158, 80, p.floor),
    // 摊开的一截
    area('M62 104 L180 104 L186 152 H62Z', p.main),
    area('M62 146 H185.5 L186 152 H62Z', p.fold),
    line('M96 114 V138 M120 114 V138 M144 114 V138 M166 114 L168 138', p.glow, 2.4),
    // 卷起来的一头，画成一圈圈的
    dot(58, 114, 38, p.shade),
    [30, 22, 14, 6].map((r, i) => dot(58, 114, r, i % 2 ? p.shade : p.glow)).join(''),
    // 绑带
    line('M78 82 Q92 98 90 128', PAPER, 6),
  ].join('')
}

function tent(p: Paint) {
  return [
    oval(100, 158, 86, 9, p.floor),
    // 后面的树
    area('M40 62 L58 100 H22Z M40 84 L62 126 H18Z', LEAF),
    box(37, 124, 6, 20, 1, WOOD_DARK),
    area('M108 44 L168 152 H124Z', p.shade),
    area('M108 44 L124 152 H34Z', p.main),
    // 掀开的门帘
    area('M102 82 L112 152 H66Z', INK),
    area('M102 82 L80 152 H66Z', p.glow),
    line('M108 44 L104 34 M108 44 L114 34', WOOD_DARK, 4.5),
    line('M168 152 L182 158 M34 152 L22 158', METAL_DARK, 3),
    line('M134 92 L146 114', p.glow, 4),
    // 月亮
    dot(150, 44, 11, GOLD),
    dot(155, 40, 9, p.bg),
  ].join('')
}

function rope(p: Paint) {
  const handle = (x: number, angle: number) =>
    turn(angle, x, 60, box(x - 8, 34, 16, 54, 7, p.main) + box(x - 8, 46, 16, 4, 0, p.glow) + box(x - 8, 54, 16, 4, 0, p.glow) + box(x - 5, 86, 10, 9, 2, METAL_DARK))
  return [
    floor(100, 170, 58, p.floor),
    line('M58 92 Q28 150 74 156 Q124 162 128 128 Q130 100 100 104 Q68 108 76 136 Q86 164 130 156 Q172 146 142 92', INK, 5.5),
    line('M58 92 Q28 150 74 156 Q100 159 116 149', p.shade, 2),
    handle(64, 14),
    handle(136, -14),
  ].join('')
}

function ball(p: Paint) {
  return [
    floor(100, 170, 44, p.floor),
    dot(100, 100, 64, p.main),
    area('M126 41.5 A64 64 0 0 1 82 161.4 Q148 138 126 41.5Z', p.shade),
    line('M36 100 H164 M100 36 V164', INK, 3.6),
    line('M57 53 Q88 100 57 147 M143 53 Q112 100 143 147', INK, 3.6),
    line('M66 58 Q78 48 90 46', p.glow, 5),
  ].join('')
}

export const sport = {
  yogamat: { name: '瑜伽垫', draw: yogamat },
  tent: { name: '帐篷', draw: tent },
  rope: { name: '跳绳', draw: rope },
  ball: { name: '篮球', draw: ball, natural: '#E07B34' },
}
