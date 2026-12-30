import { GOLD, INK, METAL, PAPER, mix, type Paint } from './paint'
import { area, box, dot, floor, line, oval, turn } from './shapes'

/** 护肤和化妆品 */

function lipstick(p: Paint) {
  return [
    floor(100, 170, 56, p.floor),
    // 膏体，斜着的切面
    area('M66 100 V62 Q68 44 96 36 V100Z', p.main),
    area('M84 43 Q90 38 96 36 V100 H84Z', p.shade),
    area('M66 62 Q68 44 96 36 Q92 54 66 62Z', p.glow),
    box(63, 88, 36, 28, 2, GOLD),
    box(63, 88, 9, 28, 2, '#F0D28E'),
    box(57, 112, 48, 54, 4, INK),
    box(57, 120, 48, 4, 0, GOLD),
    line('M65 132 V156', '#5A5A60', 4),
    // 旁边放着盖子
    box(118, 92, 40, 74, 5, INK),
    box(118, 154, 40, 5, 0, GOLD),
    line('M127 102 V140', '#5A5A60', 4),
  ].join('')
}

function mask(p: Paint) {
  return [
    floor(104, 172, 56, p.floor),
    // 后面的包装袋
    turn(9, 128, 100, box(88, 32, 78, 116, 5, p.main) + box(88, 32, 78, 13, 5, p.shade) + box(100, 124, 54, 6, 3, p.glow) + line('M150 60 V104', p.glow, 4)),
    // 敷脸的面膜，挖出眼睛、鼻子、嘴
    area('M36 82 Q36 50 78 48 Q120 50 120 82 Q122 130 102 154 Q78 174 54 154 Q34 130 36 82Z', '#FFFFFF'),
    area('M106 56 Q120 64 120 82 Q122 130 102 154 Q90 164 78 166 Q112 130 106 56Z', '#E6E9E6'),
    oval(60, 90, 11, 6.5, p.bg),
    oval(97, 90, 11, 6.5, p.bg),
    line('M78 98 V112 Q78 118 84 117', METAL, 2.6),
    area('M62 136 Q70 128 78 132 Q86 128 94 136 Q78 150 62 136Z', p.bg),
    line('M78 48 V58 M37 108 H48 M119 108 H108', METAL, 2.2),
    // 一滴精华
    area('M142 116 Q130 132 130 140 A12 12 0 0 0 154 140 Q154 132 142 116Z', '#A9D3E6'),
    line('M137 140 Q138 146 143 146', '#FFFFFF', 2.6),
  ].join('')
}

function cleanser(p: Paint) {
  const bubble = (x: number, y: number, r: number) => dot(x, y, r, '#FFFFFF') + dot(x - r * 0.3, y - r * 0.3, r * 0.28, '#CFE3EE')
  return [
    floor(98, 172, 50, p.floor),
    // 倒立着的软管：上面压扁，下面是盖子
    area('M58 34 H138 L128 138 H68Z', p.main),
    area('M118 34 H138 L128 138 H112Z', p.shade),
    box(56, 28, 84, 12, 2, p.fold),
    [66, 78, 90, 102, 114, 126].map((x) => line(`M${x} 31 V37`, p.glow, 1.8)).join(''),
    box(70, 138, 56, 30, 6, PAPER),
    line('M80 146 V160 M90 146 V160 M100 146 V160 M110 146 V160', METAL, 2),
    dot(98, 78, 18, PAPER),
    area('M98 66 Q89 78 89 83 A9 9 0 0 0 107 83 Q107 78 98 66Z', p.main),
    line('M84 110 H112 M88 118 H108', PAPER, 3),
    line('M70 50 L75 104', p.glow, 4),
    bubble(48, 156, 13),
    bubble(34, 140, 8),
    bubble(148, 158, 11),
    bubble(162, 142, 6),
    bubble(44, 124, 5),
  ].join('')
}

function sunscreen(p: Paint) {
  // 一圈太阳光，画一根转八次
  const rays = Array.from({ length: 8 }, (_, i) => turn(i * 45, 98, 100, line('M98 78 V72', p.main, 4.5))).join('')
  return [
    floor(98, 172, 42, p.floor),
    area('M62 76 Q62 60 78 60 H118 Q134 60 134 76 V152 Q134 168 118 168 H78 Q62 168 62 152Z', p.main),
    area('M114 60 H118 Q134 60 134 76 V152 Q134 168 118 168 H108 Q120 112 114 60Z', p.shade),
    box(76, 30, 44, 32, 6, PAPER),
    line('M84 38 V54 M92 38 V54 M100 38 V54 M108 38 V54', METAL, 2),
    dot(98, 100, 31, PAPER),
    dot(98, 100, 14, p.main),
    rays,
    line('M82 144 H114', PAPER, 4),
    line('M88 153 H108', PAPER, 3),
  ].join('')
}

function perfume(p: Paint) {
  return [
    floor(100, 168, 54, p.floor),
    // 喷出来的香雾
    [[148, 42, 3], [160, 34, 2.4], [160, 50, 2.6], [172, 42, 2]].map(([x, y, r]) => dot(x, y, r, '#FFFFFF')).join(''),
    box(84, 28, 32, 24, 4, GOLD),
    box(84, 28, 9, 24, 4, '#F0D28E'),
    box(112, 36, 14, 8, 3, GOLD),
    box(90, 50, 20, 14, 2, METAL),
    // 厚玻璃瓶，里面装着有颜色的香水
    box(50, 62, 100, 102, 14, mix(p.main, '#FFFFFF', 0.7)),
    box(59, 84, 82, 71, 8, p.main),
    area('M120 84 H133 Q141 84 141 92 V147 Q141 155 133 155 H120Z', p.shade),
    line('M59 72 H122', '#FFFFFF', 4),
    box(76, 100, 48, 36, 2, PAPER),
    line('M84 113 H116 M90 122 H110', INK, 2),
  ].join('')
}

export const beauty = {
  lipstick: { name: '口红', draw: lipstick, natural: '#C0333A' },
  mask: { name: '面膜', draw: mask, natural: '#6FA3A0' },
  cleanser: { name: '洗面奶', draw: cleanser, natural: '#7FB2D6' },
  sunscreen: { name: '防晒霜', draw: sunscreen, natural: '#F0A23A' },
  perfume: { name: '香水', draw: perfume, natural: '#D88FA0' },
}
