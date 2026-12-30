import { GOLD, INK, METAL, PAPER, WOOD, type Paint } from './paint'
import { area, box, dot, floor, line, oval, soft } from './shapes'

/** 鞋、包、帽子 */

function sneaker(p: Paint) {
  return [
    floor(104, 156, 70, p.floor),
    soft('M42 132 L44 82 Q56 88 70 78 Q78 94 96 80 Q116 108 144 112 Q166 116 168 132Z', p.main, 5),
    area('M40 134 V104 Q64 108 74 134Z', p.shade),
    area('M130 107 Q168 110 170 134 H122 Q132 122 130 107Z', p.glow),
    line('M74 88 Q90 100 84 132', p.fold, 2.2),
    // 鞋带
    line('M92 100 L106 88 M100 106 L114 96 M109 112 L122 103', PAPER, 4.5),
    line('M42 80 Q50 86 60 84', p.fold, 4),
    // 鞋底
    area('M36 131 H172 Q177 150 160 150 H48 Q36 150 36 131Z', PAPER),
    line('M40 145 H166', METAL, 2.5),
    line('M128 136 V143 M138 136 V143 M148 136 V143 M158 136 V143', METAL, 2),
  ].join('')
}

function boots(p: Paint) {
  return [
    floor(108, 166, 60, p.floor),
    soft('M68 40 H114 L112 100 Q124 112 146 116 Q164 120 164 146 H66 Q70 90 68 40Z', p.main, 6),
    area('M65 37 H84 Q86 100 78 149 H63 Q68 90 65 37Z', p.shade),
    // 两侧的松紧布
    area('M88 62 H106 L104 100 H92Z', p.fold),
    line('M94 66 V96 M100 66 V96', p.shade, 1.8),
    line('M116 120 Q134 124 140 146', p.fold, 2.2),
    box(65, 34, 52, 9, 4, p.glow),
    line('M70 34 Q68 22 78 24 Q84 26 80 36', p.fold, 4),
    area('M60 146 H168 V156 H100 L96 164 H60Z', INK),
  ].join('')
}

function backpack(p: Paint) {
  return [
    floor(100, 170, 50, p.floor),
    line('M84 50 Q84 30 100 30 Q116 30 116 50', p.fold, 7),
    // 两边的侧袋
    box(44, 104, 24, 48, 9, p.shade),
    box(132, 104, 24, 48, 9, p.shade),
    area('M56 84 Q56 42 100 42 Q144 42 144 84 V154 Q144 166 132 166 H68 Q56 166 56 154Z', p.main),
    area('M126 50 Q144 60 144 84 V154 Q144 166 132 166 H120 Q132 110 126 50Z', p.shade),
    line('M70 84 Q70 58 100 58 Q130 58 130 84', p.fold, 2.6),
    box(68, 104, 64, 50, 9, p.glow),
    line('M74 116 H126', p.fold, 2.6),
    box(110, 114, 5, 14, 2, GOLD),
    box(86, 76, 28, 15, 3, WOOD),
    line('M92 83.5 H108', INK, 1.8),
  ].join('')
}

function handbag(p: Paint) {
  return [
    floor(100, 166, 58, p.floor),
    line('M72 88 Q72 38 100 38 Q128 38 128 88', p.shade, 8),
    soft('M56 86 H144 L156 156 H44Z', p.main, 8),
    area('M126 82 H147 L160 158 H132Z', p.shade),
    // 盖下来的前片
    area('M52 82 H148 L142 108 Q100 134 58 108Z', p.glow),
    line('M57 106 Q100 132 143 106', p.fold, 2.4),
    box(91, 108, 18, 22, 5, GOLD),
    box(96, 116, 8, 4, 2, INK),
    dot(72, 88, 5, GOLD),
    dot(128, 88, 5, GOLD),
  ].join('')
}

function hat(p: Paint) {
  return [
    floor(108, 146, 62, p.floor),
    area('M42 126 Q40 58 98 56 Q148 56 150 122Z', p.main),
    area('M116 58 Q150 68 150 124 L122 125 Q132 86 116 58Z', p.shade),
    line('M92 57 Q68 76 68 124 M104 57 Q124 80 122 122', p.fold, 2.2),
    dot(98, 55, 5.5, p.fold),
    dot(82, 84, 2.4, p.fold),
    dot(114, 84, 2.4, p.fold),
    // 帽檐朝右前方伸出去
    area('M42 122 Q104 108 150 118 Q184 126 182 142 Q140 126 44 134Z', p.glow),
    line('M50 130 Q116 118 176 137', p.fold, 1.8),
    oval(96, 98, 14, 12, PAPER),
    line('M89 99 L94 104 L103 93', p.main, 3),
  ].join('')
}

export const bags = {
  sneaker: { name: '运动鞋', draw: sneaker },
  boots: { name: '靴子', draw: boots, natural: '#7A4E2D' },
  backpack: { name: '双肩包', draw: backpack },
  handbag: { name: '手提包', draw: handbag },
  hat: { name: '帽子', draw: hat },
}
