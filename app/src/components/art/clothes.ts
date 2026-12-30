import { GOLD, INK, METAL, PAPER, type Paint } from './paint'
import { area, box, dot, floor, line, oval, soft } from './shapes'

/** 衣服和裤子。每个函数收一套颜料，返回一段 SVG */

function dress(p: Paint) {
  return [
    floor(100, 172, 46, p.floor),
    soft('M80 36 L88 36 Q100 56 112 36 L120 36 Q121 56 130 66 L120 92 L148 156 Q100 170 52 156 L80 92 L70 66 Q79 56 80 36Z', p.main),
    area('M112 36 L122 36 Q121 56 132 66 L122 92 L150 158 Q134 163 116 165 L106 92 Q116 64 112 36Z', p.shade),
    line('M90 104 L78 158', p.fold, 2.5),
    line('M100 104 L99 162', p.fold, 2.5),
    line('M111 104 L122 158', p.fold, 2.5),
    area('M78 87 H122 L124 96 H76Z', p.glow),
    dot(100, 91.5, 3.5, GOLD),
  ].join('')
}

function tee(p: Paint) {
  return [
    floor(100, 170, 42, p.floor),
    soft('M76 42 Q100 58 124 42 L160 62 L148 90 L134 82 V156 H66 V82 L52 90 L40 62Z', p.main),
    area('M120 60 L134 82 V159 H112 Q124 110 120 60Z', p.shade),
    line('M66 84 V104 M134 84 V104', p.fold, 2.5),
    // 领口
    area('M75 40 Q100 66 125 40 L118 38 Q100 54 82 38Z', p.fold),
    box(74, 92, 15, 15, 2, p.glow),
  ].join('')
}

function shirt(p: Paint) {
  return [
    floor(100, 172, 44, p.floor),
    // 袖子
    soft('M64 50 Q44 58 42 84 L36 140 L51 142 L66 94Z', p.shade),
    soft('M136 50 Q156 58 158 84 L164 140 L149 142 L134 94Z', p.shade),
    box(33, 134, 21, 11, 3, p.glow),
    box(146, 134, 21, 11, 3, p.glow),
    soft('M76 44 L62 52 L66 94 V158 H134 V94 L138 52 L124 44 L100 56Z', p.main),
    line('M100 62 V160', p.fold, 2.5),
    [76, 94, 112, 130, 148].map((y) => dot(106, y, 2.6, p.fold)).join(''),
    // 翻领
    soft('M78 38 L100 58 L84 74 L68 48Z', p.glow, 3),
    soft('M122 38 L100 58 L116 74 L132 48Z', p.glow, 3),
    line('M78 39 L100 58 L122 39 M69 49 L84 74 L100 58 L116 74 L131 49', p.fold, 1.8),
    box(114, 92, 16, 17, 2, p.shade),
  ].join('')
}

function hoodie(p: Paint) {
  return [
    floor(100, 172, 48, p.floor),
    soft('M62 62 Q42 70 40 96 L36 138 H52 L66 104Z', p.shade, 8),
    soft('M138 62 Q158 70 160 96 L164 138 H148 L134 104Z', p.shade, 8),
    box(31, 134, 24, 12, 4, p.fold),
    box(145, 134, 24, 12, 4, p.fold),
    soft('M70 60 H130 Q140 62 138 90 V152 H62 V90 Q60 62 70 60Z', p.main, 8),
    box(58, 148, 84, 13, 5, p.fold),
    // 帽子
    area('M66 70 Q62 30 100 30 Q138 30 134 70 Q118 88 100 88 Q82 88 66 70Z', p.glow),
    area('M78 66 Q76 42 100 42 Q124 42 122 66 Q112 78 100 78 Q88 78 78 66Z', p.shade),
    line('M90 84 V108 M110 84 V104', PAPER, 3),
    dot(90, 110, 3, PAPER),
    dot(110, 106, 3, PAPER),
    // 前面的大口袋
    soft('M80 118 H120 L128 142 H72Z', p.shade, 5),
    line('M80 117 L71 141 M120 117 L129 141', p.fold, 2),
  ].join('')
}

function jeans(p: Paint) {
  return [
    floor(100, 174, 48, p.floor),
    soft('M68 36 H132 L144 164 H110 L100 88 L90 164 H56Z', p.main, 5),
    area('M118 34 H134 L147 166 H128Z', p.shade),
    area('M72 48 L86 34 H70Z', p.shade),
    box(65, 32, 70, 11, 3, p.shade),
    [74, 90, 107, 122].map((x) => box(x, 33, 5, 13, 1.5, p.glow)).join(''),
    dot(100, 38, 3.6, GOLD),
    // 口袋和裤缝用黄线，一看就是牛仔裤
    line('M70 56 Q86 58 88 44 M130 56 Q114 58 112 44', GOLD, 1.8),
    line('M100 44 V70 Q100 78 94 80', GOLD, 1.8),
    line('M80 92 L73 150', p.glow, 5),
    box(54, 156, 38, 11, 2, p.glow),
    box(108, 156, 38, 11, 2, p.glow),
  ].join('')
}

function puffer(p: Paint) {
  const rows = [66, 90, 114, 138]
  // 一节一节鼓起来的袖子和衣身
  const sleeve = (x: number, lean: number) =>
    [70, 90, 110, 130].map((y, i) => box(x + lean * i, y, 27, 23, 11, i % 2 ? p.main : p.shade)).join('')
  return [
    floor(100, 174, 52, p.floor),
    sleeve(40, -3),
    sleeve(133, 3),
    rows.map((y) => box(60, y, 80, 26, 11, p.main)).join(''),
    rows.map((y) => box(118, y + 2, 22, 22, 10, p.shade)).join(''),
    rows.map((y) => line(`M70 ${y + 6} H88`, p.glow, 3.5)).join(''),
    rows.slice(1).map((y) => line(`M66 ${y + 1} H134`, p.fold, 1.6)).join(''),
    // 立领
    box(70, 40, 60, 32, 12, p.shade),
    oval(100, 48, 22, 7, INK),
    box(97.5, 56, 5, 106, 2, METAL),
    box(95.5, 66, 9, 12, 3, GOLD),
  ].join('')
}

export const clothes = {
  dress: { name: '连衣裙', draw: dress },
  tee: { name: 'T恤', draw: tee },
  shirt: { name: '衬衫', draw: shirt },
  hoodie: { name: '卫衣', draw: hoodie },
  jeans: { name: '牛仔裤', draw: jeans, natural: '#3F628F' },
  puffer: { name: '羽绒服', draw: puffer },
}
