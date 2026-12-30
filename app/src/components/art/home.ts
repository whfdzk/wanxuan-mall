import { GOLD, INK, METAL, METAL_DARK, PAPER, WOOD, type Paint } from './paint'
import { area, box, dot, floor, line, oval, soft, turn } from './shapes'

/** 抱枕、床品、毛巾这些家纺和收纳 */

function cushion(p: Paint) {
  return [
    floor(100, 164, 58, p.floor),
    soft('M42 44 Q100 58 158 44 Q144 100 158 158 Q100 144 42 158 Q56 100 42 44Z', p.main, 10),
    area('M160 42 Q146 100 160 160 Q130 152 104 150 Q142 116 140 48Z', p.shade),
    // 四角的褶子
    line('M50 52 L66 66 M150 52 L136 66 M50 150 L66 136 M150 150 L136 136', p.fold, 2.6),
    // 中间的花样
    line('M100 72 L128 100 L100 128 L72 100Z', p.glow, 6),
    line('M100 86 L114 100 L100 114 L86 100Z', p.glow, 5),
  ].join('')
}

function bedding(p: Paint) {
  return [
    floor(100, 168, 70, p.floor),
    // 枕头
    soft('M58 48 Q100 40 142 48 Q148 64 142 78 Q100 84 58 78 Q52 64 58 48Z', p.glow, 8),
    line('M64 54 Q100 48 136 54', p.fold, 1.8),
    // 三层叠好的被套床单，右边是对折的圆边
    box(36, 84, 128, 28, 13, p.main),
    box(36, 110, 128, 28, 13, PAPER),
    box(36, 136, 128, 28, 13, p.shade),
    line('M46 98 H150 M46 124 H150 M46 150 H150', p.fold, 1.8),
    [60, 84, 108].map((x) => dot(x, 117, 2.6, p.main) + dot(x + 12, 131, 2.6, p.main)).join(''),
    // 扎一根布带，写着四件套的吊牌
    box(120, 82, 13, 84, 2, GOLD),
    line('M126 110 L140 124', INK, 1.6),
    box(134, 120, 22, 28, 3, '#FFFFFF'),
    line('M139 130 H151 M139 136 H151 M139 142 H147', INK, 1.8),
  ].join('')
}

function towel(p: Paint) {
  return [
    floor(100, 174, 44, p.floor),
    // 挂杆
    box(28, 40, 144, 8, 4, METAL),
    dot(30, 44, 8, METAL_DARK),
    dot(170, 44, 8, METAL_DARK),
    box(58, 38, 84, 104, 6, p.shade),
    box(52, 36, 84, 120, 6, p.main),
    area('M118 36 H130 Q136 36 136 42 V156 H118Z', p.shade),
    box(52, 116, 84, 7, 0, PAPER),
    box(52, 127, 84, 3, 0, PAPER),
    box(52, 134, 84, 7, 0, PAPER),
    line('M66 50 V100 M80 50 V100', p.glow, 3),
    // 毛边
    Array.from({ length: 14 }, (_, i) => line(`M${55 + i * 6} 156 V163`, p.fold, 2)).join(''),
  ].join('')
}

function storageBox(p: Paint) {
  return [
    floor(100, 166, 64, p.floor),
    area('M42 76 H158 L150 158 Q150 164 144 164 H56 Q50 164 50 158Z', p.main),
    area('M126 76 H158 L150 158 Q150 164 144 164 H126Z', p.shade),
    // 露在外面的衣物
    area('M58 66 Q70 44 90 56 Q104 38 122 54 Q138 50 142 66Z', PAPER),
    line('M84 66 Q86 58 92 56 M116 66 Q118 58 124 55', METAL, 2.4),
    box(36, 62, 128, 18, 6, p.glow),
    line('M44 80 H156', p.fold, 2),
    box(82, 96, 36, 13, 6.5, p.fold),
    box(72, 124, 44, 24, 3, '#FFFFFF'),
    line('M79 132 H109 M79 140 H98', INK, 2),
  ].join('')
}

function rug(p: Paint) {
  // 上下两排流苏
  const fringe = Array.from({ length: 17 }, (_, i) => line(`M${24 + i * 9.5} 144 L${22 + i * 9.8} 155`, WOOD, 2.4)).join('')
  const back = Array.from({ length: 13 }, (_, i) => line(`M${55 + i * 7.5} 62 V54`, WOOD, 2)).join('')
  return [
    oval(100, 152, 88, 7, p.floor),
    fringe,
    back,
    area('M54 60 H146 L178 146 H22Z', p.main),
    area('M62 68 H138 L163 137 H37Z', p.glow),
    area('M68 74 H132 L153 131 H47Z', p.main),
    area('M100 78 L126 102 L100 127 L74 102Z', PAPER),
    area('M100 88 L114 102 L100 117 L86 102Z', p.shade),
    line('M74 82 L66 94 M126 82 L134 94 M62 112 L56 124 M138 112 L144 124', PAPER, 3.5),
  ].join('')
}

export const home = {
  cushion: { name: '抱枕', draw: cushion },
  bedding: { name: '四件套', draw: bedding },
  towel: { name: '毛巾', draw: towel },
  box: { name: '收纳盒', draw: storageBox },
  rug: { name: '地毯', draw: rug },
}

/** 厨房用品 */

function thermos(p: Paint) {
  return [
    floor(100, 174, 34, p.floor),
    line('M124 54 Q146 60 142 86', p.fold, 5),
    box(72, 64, 56, 106, 12, p.main),
    area('M110 64 H116 Q128 64 128 76 V158 Q128 170 116 170 H106 Q116 116 110 64Z', p.shade),
    box(76, 30, 48, 32, 8, INK),
    line('M84 38 V54 M92 38 V54 M100 38 V54 M108 38 V54 M116 38 V54', METAL_DARK, 2),
    box(74, 59, 52, 8, 2, METAL),
    line('M82 80 V126', p.glow, 5),
    box(72, 144, 56, 6, 0, p.glow),
    area('M100 98 Q90 112 90 118 A10 10 0 0 0 110 118 Q110 112 100 98Z', PAPER),
  ].join('')
}

function pan(p: Paint) {
  return [
    floor(88, 158, 48, p.floor),
    line('M84 68 Q76 58 84 50 T84 32 M104 68 Q96 58 104 50 T104 32', '#FFFFFF', 4.5),
    // 长柄
    turn(-14, 148, 96, box(140, 90, 48, 13, 6, WOOD) + box(136, 90, 14, 13, 3, METAL)),
    line('M34 100 Q20 96 22 108 Q24 116 38 112', METAL_DARK, 5),
    area('M30 96 H150 Q146 154 90 154 Q34 154 30 96Z', p.main),
    area('M150 96 Q146 154 90 154 Q82 154 76 152 Q124 146 130 96Z', p.shade),
    oval(90, 96, 60, 14, p.glow),
    oval(90, 97, 52, 10, p.shade),
    // 锅里炒着的菜
    oval(74, 96, 11, 4.5, '#7FB069'),
    oval(98, 98, 12, 4.5, '#D5523F'),
    oval(116, 95, 9, 3.6, GOLD),
    line('M44 116 Q50 134 62 142', p.glow, 4),
  ].join('')
}

function bowl(p: Paint) {
  return [
    floor(100, 162, 46, p.floor),
    line('M116 92 L168 44 M124 94 L176 52', '#8A5A36', 5),
    area('M36 90 H164 Q160 152 118 154 H82 Q40 152 36 90Z', p.main),
    area('M164 90 Q160 152 118 154 H100 Q138 144 144 90Z', p.shade),
    box(78, 150, 44, 11, 3, p.shade),
    oval(100, 90, 64, 15, p.glow),
    oval(100, 91, 56, 11, PAPER),
    // 堆得冒尖的米饭
    area('M52 90 Q60 64 100 62 Q140 64 148 90 Q124 101 100 101 Q76 101 52 90Z', '#FFFFFF'),
    line('M78 82 L83 80 M96 74 L101 75 M114 83 L119 81 M92 90 L97 91 M126 90 L131 88', METAL, 2.4),
    line('M48 118 Q54 124 60 118 T72 118 T84 118 T96 118 T108 118 T120 118 T132 118 T144 118', p.fold, 2.8),
  ].join('')
}

function mug(p: Paint) {
  return [
    floor(94, 164, 46, p.floor),
    line('M78 52 Q70 42 78 34 T78 18 M102 52 Q94 42 102 34 T102 18', '#FFFFFF', 5),
    line('M134 84 Q168 80 164 108 Q160 134 134 132', p.shade, 11),
    area('M50 68 H138 V142 Q138 160 120 160 H68 Q50 160 50 142Z', p.main),
    area('M116 68 H138 V142 Q138 160 120 160 H108 Q120 120 116 68Z', p.shade),
    oval(94, 68, 44, 10, p.glow),
    oval(94, 69, 37, 7, '#6B4226'),
    // 杯身上一颗星
    area('M88 94 L93 106 L106 107 L96 115 L99 128 L88 121 L77 128 L80 115 L70 107 L83 106Z', PAPER),
  ].join('')
}

function board(p: Paint) {
  return [
    floor(100, 170, 58, p.floor),
    turn(
      -8,
      100,
      100,
      [
        area('M88 26 H112 Q120 26 120 34 V56 H140 Q152 56 152 68 V152 Q152 164 140 164 H60 Q48 164 48 152 V68 Q48 56 60 56 H80 V34 Q80 26 88 26Z', p.main),
        area('M142 56 Q152 58 152 68 V152 Q152 164 140 164 H60 Q52 164 50 159 H134 Q142 159 142 150Z', p.shade),
        dot(100, 41, 6, p.bg),
        line('M62 76 Q88 82 132 74 M60 92 Q100 98 130 90 M62 146 Q96 152 132 144', p.fold, 2),
      ].join(''),
    ),
    // 切好的黄瓜片
    [[82, 116], [100, 108], [118, 112]].map(([x, y]) => dot(x, y, 13, '#5F9550') + dot(x, y, 10, '#D5EBB5') + dot(x - 3, y, 1.6, '#9DC27C') + dot(x + 3, y + 2, 1.6, '#9DC27C')).join(''),
    line('M72 138 L132 130', METAL, 9),
    line('M134 130 L154 127', INK, 9),
  ].join('')
}

export const kitchen = {
  thermos: { name: '保温杯', draw: thermos },
  pan: { name: '炒锅', draw: pan, natural: '#3B3D43' },
  bowl: { name: '碗', draw: bowl },
  mug: { name: '马克杯', draw: mug },
  board: { name: '砧板', draw: board, natural: '#D2A671' },
}
