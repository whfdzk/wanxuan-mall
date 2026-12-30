// 商品图不存图片，按代号画。50 种商品归成二十来种轮廓，画布是 64 × 64。
// main 填商品自己的颜色，dark 压一层半透明的黑当暗部，line 是细线条

export interface ArtShape {
  main: string[]
  dark?: string[]
  line?: string[]
}

type ShapeName =
  | 'dress' | 'tee' | 'top' | 'jeans' | 'shoe' | 'boots' | 'bag' | 'hat' | 'headphone' | 'keyboard' | 'mouse'
  | 'slab' | 'speaker' | 'fan' | 'kettle' | 'dryer' | 'lamp' | 'soft' | 'box' | 'bottle' | 'pan'
  | 'cup' | 'bowl' | 'book' | 'board' | 'pouch' | 'stick' | 'tube' | 'plush' | 'stroller' | 'roll' | 'tent' | 'rope' | 'ball'

const SHAPES: Record<ShapeName, ArtShape> = {
  dress: {
    main: ['M24 8l3 6h10l3-6 5 3-3 15 12 28q-22 8-44 0l12-28-3-15z'],
    dark: ['M22 26h20l1.5 4h-23z'],
    line: ['M27 34l-6 20M37 34l6 20'],
  },
  tee: {
    main: ['M23 11q9 7 18 0l15 8-5 13-7-3v25H20V29l-7 3-5-13z'],
    dark: ['M23 11q9 7 18 0l-2 5q-7 4-14 0z'],
  },
  top: {
    main: ['M23 11q9 7 18 0l15 8-5 13-7-3v25H20V29l-7 3-5-13z'],
    dark: ['M23 11q9 7 18 0l-2 5q-7 4-14 0z'],
    line: ['M32 20v34'],
  },
  jeans: {
    main: ['M20 8h24l5 48H36l-4-30-4 30H15z'],
    dark: ['M20 8h24l.7 6H19.3z'],
    line: ['M32 14v12M22 20q5 3 7-4M42 20q-5 3-7-4'],
  },
  shoe: {
    main: ['M8 24q6 4 12-2l10 12 20 5q7 2 6 9H8z'],
    dark: ['M8 45h48v3q0 3-3 3H8z'],
    line: ['M24 32l4-4M29 36l4-4'],
  },
  boots: {
    main: ['M20 8h17v28l14 6q4 2 4 8H20z'],
    dark: ['M20 48h35v4H42l-2 3H20z', 'M20 8h17v5H20z'],
  },
  bag: {
    main: ['M14 22h36l4 32H10z'],
    dark: ['M20 36h24v12H20z'],
    line: ['M23 24v-6q0-8 9-8t9 8v6'],
  },
  hat: {
    main: ['M16 38q-2-24 16-24t16 24z'],
    dark: ['M6 38h52q2 8-26 8T6 38z'],
    line: ['M32 14v24'],
  },
  headphone: {
    main: ['M10 34h9v20h-4q-5 0-5-5zM45 34h9v15q0 5-5 5h-4z'],
    line: ['M12 36v-6q0-19 20-19t20 19v6'],
    dark: ['M16 34h3v20h-3zM45 34h3v20h-3z'],
  },
  keyboard: {
    main: ['M6 20h52q2 0 2 2v22q0 2-2 2H6q-2 0-2-2V22q0-2 2-2z'],
    dark: ['M9 25h6v5H9zM18 25h6v5h-6zM27 25h6v5h-6zM36 25h6v5h-6zM45 25h10v5H45zM9 35h8v5H9zM20 35h24v5H20zM47 35h8v5h-8z'],
  },
  mouse: {
    main: ['M32 8q15 0 15 17v14q0 17-15 17T17 39V25Q17 8 32 8z'],
    dark: ['M30 15h4v10h-4z'],
    line: ['M17 29h30'],
  },
  slab: {
    main: ['M21 7h22q5 0 5 5v40q0 5-5 5H21q-5 0-5-5V12q0-5 5-5z'],
    dark: ['M21 13h9v9h-9z'],
    line: ['M26 51h12'],
  },
  speaker: {
    main: ['M20 7h24q4 0 4 4v42q0 4-4 4H20q-4 0-4-4V11q0-4 4-4z'],
    dark: ['M32 28a11 11 0 1 1 0 22 11 11 0 0 1 0-22z', 'M32 13a4.5 4.5 0 1 1 0 9 4.5 4.5 0 0 1 0-9z'],
  },
  fan: {
    main: ['M32 6a19 19 0 1 1 0 38 19 19 0 0 1 0-38z', 'M29 44h6v8h9v5H20v-5h9z'],
    dark: ['M32 25q-9-14 2-14 8 3-2 14zM32 25q16-2 11 8-7 5-11-8zM32 25q-7 15-13 6-1-9 13-6z'],
  },
  kettle: {
    main: ['M20 17h22l5 36H15z', 'M18 22L8 19l7 12z'],
    dark: ['M20 17h22v-4H20zM28 13v-4h6v4z'],
    line: ['M43 22q13 0 9 13-1 6-6 8'],
  },
  dryer: {
    main: ['M8 14h32q14 0 14 11T40 36H8z', 'M28 36h11l-3 21H25z'],
    dark: ['M8 14h5v22H8z', 'M41 19a6 6 0 1 1 0 12 6 6 0 0 1 0-12z'],
  },
  lamp: {
    main: ['M22 8h20l9 24H13z'],
    dark: ['M20 52h24v5H20z'],
    line: ['M32 32v20'],
  },
  soft: {
    main: ['M10 12q22 6 44 0 -6 20 0 40-22-6-44 0 6-20 0-40z'],
    line: ['M20 24q12 3 24 0M20 32q12 3 24 0M20 40q12 3 24 0'],
  },
  box: {
    main: ['M8 22h48v32H8z'],
    dark: ['M5 14h54v9H5z', 'M26 31h12v5H26z'],
  },
  bottle: {
    main: ['M22 20h20q3 3 3 8v25q0 4-4 4H23q-4 0-4-4V28q0-5 3-8z'],
    dark: ['M24 7h16v11H24z', 'M19 34h26v11H19z'],
  },
  pan: {
    main: ['M6 24h38q0 24-19 24T6 24z'],
    dark: ['M44 24h16v6H43z', 'M4 21h42v4H4z'],
  },
  cup: {
    main: ['M11 18h34v22q0 13-13 13h-8q-13 0-13-13z'],
    dark: ['M11 18h34v5H11z'],
    line: ['M45 26q11-1 9 8-2 7-10 7'],
  },
  bowl: {
    main: ['M6 24h52q-2 22-18 26H24Q8 46 6 24z'],
    dark: ['M6 24h52l-.8 5H6.8z', 'M23 50h18v5H23z'],
  },
  book: {
    main: ['M12 8h36q4 0 4 4v44H16q-4 0-4-4z'],
    dark: ['M12 8h7v48h-3q-4 0-4-4z'],
    line: ['M27 22h16M27 29h11'],
  },
  board: {
    main: ['M27 6h10v10h9q4 0 4 4v33q0 4-4 4H18q-4 0-4-4V20q0-4 4-4h9z'],
    dark: ['M32 9a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5z'],
    line: ['M22 26v22M30 24v26M39 28v18'],
  },
  pouch: {
    main: ['M15 9h34l3 47H12z'],
    dark: ['M15 9h34l.5 6h-35z', 'M22 28h20v16H22z'],
    line: ['M26 34h12M26 39h8'],
  },
  stick: {
    main: ['M26 28V15l12-7v20z'],
    dark: ['M24 28h16v9H24z', 'M21 37h22v20H21z'],
  },
  tube: {
    main: ['M17 8h30l-5 38H22z'],
    dark: ['M22 47h20v10H22z', 'M17 8h30l-.5 4h-29z'],
    line: ['M26 22h12M27 28h10'],
  },
  plush: {
    main: [
      'M21 5a6 6 0 1 1 0 12 6 6 0 0 1 0-12zM43 5a6 6 0 1 1 0 12 6 6 0 0 1 0-12z',
      'M32 34q13 0 15 14 1 10-15 10t-15-10q2-14 15-14z',
      'M32 9a14 14 0 1 1 0 28 14 14 0 0 1 0-28z',
    ],
    dark: ['M26 21a2 2 0 1 1 0 4 2 2 0 0 1 0-4zM38 21a2 2 0 1 1 0 4 2 2 0 0 1 0-4zM29 28h6l-3 4z'],
  },
  stroller: {
    main: ['M10 28Q12 9 30 9v19h20q0 16-17 16h-7Q12 44 10 28z'],
    dark: ['M20 47a5 5 0 1 1 0 10 5 5 0 0 1 0-10zM40 47a5 5 0 1 1 0 10 5 5 0 0 1 0-10z'],
    line: ['M50 28l6-12M24 44l-3 5M36 44l3 5'],
  },
  roll: {
    main: ['M18 14h36v30H18z', 'M18 14a15 15 0 1 0 0 30z'],
    dark: ['M18 21a8 8 0 1 1 0 16 8 8 0 0 1 0-16z'],
    line: ['M30 14v30M44 14v30'],
  },
  tent: {
    main: ['M32 11l27 41H5z'],
    dark: ['M32 24l10 28H22z'],
    line: ['M32 11V6'],
  },
  rope: {
    main: ['M10 8h8v20h-8zM46 8h8v20h-8z'],
    dark: ['M10 13h8v3h-8zM46 13h8v3h-8z'],
    line: ['M14 28q0 28 18 28t18-28'],
  },
  ball: {
    main: ['M32 7a25 25 0 1 1 0 50 25 25 0 0 1 0-50z'],
    line: ['M7 32h50M32 7v50M15 14q14 18 0 36M49 14q-14 18 0 36'],
  },
}

/** 代号 → 中文名和用哪种轮廓。类目编辑里的下拉框也用它 */
export const ARTS: Record<string, { name: string; shape: ShapeName }> = {
  dress: { name: '连衣裙', shape: 'dress' },
  tee: { name: 'T恤', shape: 'tee' },
  shirt: { name: '衬衫', shape: 'top' },
  hoodie: { name: '卫衣', shape: 'top' },
  jeans: { name: '牛仔裤', shape: 'jeans' },
  puffer: { name: '羽绒服', shape: 'top' },
  sneaker: { name: '运动鞋', shape: 'shoe' },
  boots: { name: '靴子', shape: 'boots' },
  backpack: { name: '双肩包', shape: 'bag' },
  handbag: { name: '手提包', shape: 'bag' },
  hat: { name: '帽子', shape: 'hat' },
  headphone: { name: '耳机', shape: 'headphone' },
  keyboard: { name: '键盘', shape: 'keyboard' },
  mouse: { name: '鼠标', shape: 'mouse' },
  powerbank: { name: '充电宝', shape: 'slab' },
  speaker: { name: '音箱', shape: 'speaker' },
  phonecase: { name: '手机壳', shape: 'slab' },
  fan: { name: '电风扇', shape: 'fan' },
  humidifier: { name: '加湿器', shape: 'bottle' },
  kettle: { name: '电水壶', shape: 'kettle' },
  hairdryer: { name: '吹风机', shape: 'dryer' },
  lamp: { name: '台灯', shape: 'lamp' },
  cushion: { name: '抱枕', shape: 'soft' },
  bedding: { name: '四件套', shape: 'soft' },
  towel: { name: '毛巾', shape: 'soft' },
  box: { name: '收纳盒', shape: 'box' },
  rug: { name: '地毯', shape: 'soft' },
  thermos: { name: '保温杯', shape: 'bottle' },
  pan: { name: '炒锅', shape: 'pan' },
  bowl: { name: '碗', shape: 'bowl' },
  mug: { name: '马克杯', shape: 'cup' },
  board: { name: '砧板', shape: 'board' },
  nuts: { name: '坚果', shape: 'pouch' },
  tea: { name: '茶叶', shape: 'pouch' },
  coffee: { name: '咖啡', shape: 'pouch' },
  cookie: { name: '饼干', shape: 'pouch' },
  honey: { name: '蜂蜜', shape: 'bottle' },
  lipstick: { name: '口红', shape: 'stick' },
  mask: { name: '面膜', shape: 'pouch' },
  cleanser: { name: '洗面奶', shape: 'tube' },
  sunscreen: { name: '防晒霜', shape: 'tube' },
  perfume: { name: '香水', shape: 'bottle' },
  blocks: { name: '积木', shape: 'box' },
  plush: { name: '毛绒玩具', shape: 'plush' },
  picturebook: { name: '绘本', shape: 'book' },
  stroller: { name: '婴儿推车', shape: 'stroller' },
  yogamat: { name: '瑜伽垫', shape: 'roll' },
  tent: { name: '帐篷', shape: 'tent' },
  rope: { name: '跳绳', shape: 'rope' },
  ball: { name: '篮球', shape: 'ball' },
}

/** 不认识的代号画成一个盒子，总比空着好 */
export function shapeOf(art: string): ArtShape {
  return SHAPES[ARTS[art]?.shape ?? 'box']
}
