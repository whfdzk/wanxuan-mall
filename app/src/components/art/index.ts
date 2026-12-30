import { appliance } from './appliance'
import { bags } from './bags'
import { beauty } from './beauty'
import { clothes } from './clothes'
import { digital } from './digital'
import { food } from './food'
import { home, kitchen } from './home'
import { makePaint, type Paint } from './paint'
import { kids, sport } from './play'

export interface ArtItem {
  name: string
  draw: (p: Paint) => string
  /** 这种东西本来的颜色，商品没标颜色时用 */
  natural?: string
}

/** 所有能画的商品，键就是接口里的 art */
export const ARTS: Record<string, ArtItem> = {
  ...clothes, ...bags, ...digital, ...appliance, ...home, ...kitchen, ...food, ...beauty, ...kids, ...sport,
}

/** 后端以后加了新代号、前端还没来得及画时，先画一个打包好的纸箱顶着 */
const PARCEL: ArtItem = { name: '商品', draw: ARTS.box.draw, natural: '#C9A06A' }

/** 画一件商品，返回底色和画布里的内容 */
export function drawArt(art: string, color: string, id: number) {
  const item = ARTS[art] ?? PARCEL
  const paint = makePaint(color, id, item.natural)
  return { name: item.name, bg: paint.bg, content: item.draw(paint) }
}
