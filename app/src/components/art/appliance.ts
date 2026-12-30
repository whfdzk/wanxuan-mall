import { GOLD, INK, METAL, METAL_DARK, PAPER, type Paint } from './paint'
import { area, box, dot, floor, line, soft, turn } from './shapes'

/** 小家电 */

function fan(p: Paint) {
  // 一片扇叶画好，转三次
  const blade = area('M100 78 Q78 66 84 42 Q104 34 112 50 Q114 66 100 78Z', p.main)
  const wires = [0, 45, 90, 135].map((a) => turn(a, 100, 80, line('M50 80 H150', METAL, 1.6))).join('')
  return [
    floor(100, 172, 42, p.floor),
    box(95, 122, 10, 42, 3, p.shade),
    area('M70 170 Q70 158 100 158 Q130 158 130 170Z', p.main),
    dot(100, 80, 52, PAPER),
    [0, 120, 240].map((a) => turn(a, 100, 80, blade)).join(''),
    wires,
    `<circle cx="100" cy="80" r="50" fill="none" stroke="${p.shade}" stroke-width="6"/>`,
    `<circle cx="100" cy="80" r="33" fill="none" stroke="${METAL}" stroke-width="1.6"/>`,
    dot(100, 80, 10, p.shade),
    dot(100, 80, 4, GOLD),
    dot(100, 142, 3, GOLD),
  ].join('')
}

function humidifier(p: Paint) {
  return [
    floor(100, 172, 46, p.floor),
    // 冒出来的水雾
    dot(100, 44, 11, '#FFFFFF'),
    dot(114, 34, 13, '#FFFFFF'),
    dot(131, 27, 8, '#FFFFFF'),
    dot(92, 28, 6, '#FFFFFF'),
    area('M60 108 Q62 66 100 62 Q138 66 140 108 V150 Q140 168 122 168 H78 Q60 168 60 150Z', p.main),
    area('M116 66 Q140 76 140 108 V150 Q140 168 122 168 H112 Q130 116 116 66Z', p.shade),
    box(88, 54, 24, 12, 4, p.fold),
    // 能看到水位的窗
    box(74, 92, 26, 48, 12, PAPER),
    area('M74 114 Q81 109 87 114 T100 114 V128 Q100 140 88 140 H86 Q74 140 74 128Z', '#8CC1E8'),
    dot(116, 152, 5, GOLD),
    line('M72 154 H98', p.glow, 4),
  ].join('')
}

function kettle(p: Paint) {
  return [
    floor(98, 172, 54, p.floor),
    line('M134 74 Q166 72 162 108 Q160 134 140 138', INK, 11),
    // 壶嘴
    soft('M64 72 L42 66 L62 98Z', p.shade, 5),
    area('M66 58 H130 L142 156 H54Z', p.main),
    area('M114 58 H130 L142 156 H122Z', p.shade),
    line('M76 72 L70 130', p.glow, 5),
    box(63, 50, 70, 12, 6, p.fold),
    box(88, 38, 20, 14, 6, INK),
    // 水位线
    box(92, 88, 14, 48, 7, PAPER),
    box(92, 108, 14, 28, 7, '#8CC1E8'),
    box(48, 154, 100, 13, 5, INK),
    dot(136, 160, 2.6, GOLD),
  ].join('')
}

function hairdryer(p: Paint) {
  return [
    floor(112, 170, 44, p.floor),
    line('M124 152 Q132 172 158 164 Q174 158 172 142', INK, 4),
    soft('M102 98 H132 L138 150 H116Z', p.shade, 7),
    // 风筒
    area('M58 56 L112 46 Q152 44 152 78 Q152 112 112 110 L58 100Z', p.main),
    area('M58 84 L152 84 Q148 112 112 110 L58 100Z', p.shade),
    box(38, 58, 22, 40, 4, INK),
    dot(120, 78, 22, p.glow),
    dot(120, 78, 14, INK),
    line('M112 74 H128 M111 79 H129 M113 84 H127', METAL, 1.8),
    box(115, 116, 8, 18, 4, GOLD),
    // 吹出来的风
    line('M30 66 H18 M30 78 H12 M30 90 H18', '#FFFFFF', 4),
  ].join('')
}

function lamp(p: Paint) {
  return [
    // 灯光
    area('M50 82 L104 58 L118 166 H22Z', '#FFF3C4'),
    floor(120, 170, 46, p.floor),
    line('M128 160 L148 98', METAL_DARK, 6),
    line('M148 98 L92 52', METAL_DARK, 6),
    dot(148, 98, 7, p.fold),
    dot(92, 52, 6, p.fold),
    // 灯罩
    dot(77, 77, 11, '#FFFFFF'),
    soft('M72 42 L94 36 L106 58 L50 82 Q50 56 72 42Z', p.main, 6),
    area('M94 34 L109 58 L78 71 Q92 54 88 36Z', p.shade),
    area('M96 168 Q96 156 128 156 Q160 156 160 168Z', p.main),
    dot(128, 162, 3, GOLD),
  ].join('')
}

export const appliance = {
  fan: { name: '电风扇', draw: fan },
  humidifier: { name: '加湿器', draw: humidifier },
  kettle: { name: '电水壶', draw: kettle },
  hairdryer: { name: '吹风机', draw: hairdryer },
  lamp: { name: '台灯', draw: lamp },
}
