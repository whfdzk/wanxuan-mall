import { GOLD, INK, METAL, METAL_DARK, PAPER, type Paint } from './paint'
import { area, box, dot, floor, line, oval, turn } from './shapes'

/** 耳机、键盘这些数码配件 */

function headphone(p: Paint) {
  return [
    floor(100, 168, 52, p.floor),
    line('M50 108 Q46 40 100 40 Q154 40 150 108', p.main, 13),
    line('M66 62 Q80 47 100 47 Q120 47 134 62', p.glow, 5),
    box(45, 90, 10, 24, 3, METAL),
    box(145, 90, 10, 24, 3, METAL),
    // 靠耳朵的软垫画在里侧，外壳画在外侧
    box(56, 98, 18, 56, 9, INK),
    box(126, 98, 18, 56, 9, INK),
    box(36, 96, 28, 60, 13, p.main),
    box(136, 96, 28, 60, 13, p.shade),
    line('M46 110 V142', p.glow, 4),
    dot(150, 126, 5, p.glow),
  ].join('')
}

function keyboard(p: Paint) {
  const row = (y: number, start: number, widths: number[], colors: string[]) => {
    let x = start
    return widths
      .map((w, i) => {
        const key = box(x, y, w - 3, 13, 3, colors[i % colors.length])
        x += w
        return key
      })
      .join('')
  }
  const eleven = Array(11).fill(11.6)
  return [
    floor(100, 150, 78, p.floor),
    line('M100 66 Q100 44 124 42 Q146 40 148 26', INK, 4),
    box(24, 66, 152, 78, 10, p.shade),
    box(24, 62, 152, 76, 10, p.main),
    box(31, 69, 138, 62, 5, p.shade),
    row(72, 37, eleven, [GOLD, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, p.glow]),
    row(87, 37, eleven, [PAPER]),
    row(102, 37, [16, 11.6, 11.6, 11.6, 11.6, 11.6, 11.6, 11.6, 11.6, 18.8], [p.glow, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, PAPER, GOLD]),
    row(117, 37, [16, 14, 66, 14, 17.6], [p.glow, p.glow, PAPER, p.glow, p.glow]),
  ].join('')
}

function mouse(p: Paint) {
  return [
    floor(102, 168, 40, p.floor),
    line('M100 54 Q100 34 120 34 Q140 34 142 20', INK, 4),
    area('M62 92 Q62 48 100 48 Q138 48 138 92 V122 Q138 166 100 166 Q62 166 62 122Z', p.main),
    area('M112 50 Q138 56 138 92 V122 Q138 160 108 165 Q128 110 112 50Z', p.shade),
    line('M100 49 V96 M63 98 Q100 108 137 98', p.fold, 2.4),
    box(93, 62, 14, 26, 7, INK),
    box(97, 67, 6, 14, 3, GOLD),
    line('M74 116 Q74 142 84 150', p.glow, 4),
  ].join('')
}

function powerbank(p: Paint) {
  return [
    floor(98, 170, 46, p.floor),
    // 一根短短的充电线
    line('M124 44 Q124 26 142 28 Q164 32 160 72 Q158 92 166 104', INK, 4),
    box(159, 100, 14, 18, 3, INK),
    box(162, 117, 8, 9, 1, METAL),
    box(118, 36, 12, 12, 2, METAL_DARK),
    box(58, 42, 82, 124, 14, p.main),
    area('M118 42 H126 Q140 42 140 56 V152 Q140 166 126 166 H118Z', p.shade),
    area('M100 74 L80 110 H95 L90 136 L114 98 H98 L106 74Z', PAPER),
    [72, 82, 92].map((x) => dot(x, 152, 3, GOLD)).join(''),
    dot(102, 152, 3, p.fold),
    line('M68 56 V88', p.glow, 4),
  ].join('')
}

function speaker(p: Paint) {
  const holes: string[] = []
  // 网罩：一排排错开的小圆点
  for (let y = 0; y < 8; y++) {
    for (let x = 0; x < 6; x++) holes.push(dot(66 + x * 13 + (y % 2) * 5, 76 + y * 9, 2.4, p.fold))
  }
  return [
    floor(100, 170, 48, p.floor),
    box(52, 44, 96, 122, 22, p.main),
    area('M124 44 H126 Q148 44 148 66 V144 Q148 166 126 166 H116 Q132 110 124 44Z', p.shade),
    holes.join(''),
    oval(100, 52, 42, 10, p.glow),
    oval(100, 51, 34, 7, INK),
    line('M88 51 H94 M91 48.5 V53.5 M106 51 H112', PAPER, 1.8),
    box(62, 148, 76, 7, 3.5, GOLD),
  ].join('')
}

function phonecase(p: Paint) {
  return turn(
    -6,
    100,
    100,
    [
      oval(104, 172, 40, 5, p.floor),
      box(62, 30, 78, 138, 16, p.shade),
      box(59, 28, 78, 138, 16, p.main),
      box(64, 33, 68, 128, 12, p.glow),
      // 壳上的图案：一座小山和太阳
      area('M64 122 L84 98 L98 112 L114 88 L132 112 V149 Q132 161 120 161 H76 Q64 161 64 149Z', p.main),
      area('M64 138 L92 122 L132 142 V149 Q132 161 120 161 H76 Q64 161 64 149Z', p.shade),
      dot(116, 74, 9, GOLD),
      box(68, 38, 32, 32, 9, INK),
      dot(77, 47, 5, METAL_DARK),
      dot(91, 47, 5, METAL_DARK),
      dot(77, 61, 5, METAL_DARK),
      dot(91, 61, 2.6, PAPER),
    ].join(''),
  )
}

export const digital = {
  headphone: { name: '耳机', draw: headphone },
  keyboard: { name: '键盘', draw: keyboard },
  mouse: { name: '鼠标', draw: mouse },
  powerbank: { name: '充电宝', draw: powerbank },
  speaker: { name: '音箱', draw: speaker },
  phonecase: { name: '手机壳', draw: phonecase },
}
