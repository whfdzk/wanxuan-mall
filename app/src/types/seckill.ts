export type SeckillState = 'COMING' | 'RUNNING' | 'ENDED'

export interface SeckillItem {
  id: number
  productId: number
  skuId: number
  title: string
  specText: string
  art: string
  color: string
  price: number
  originPrice: number
  total: number
  left: number
  /** 我抢到哪一步了 */
  mine: 'NONE' | 'QUEUING' | 'BOUGHT'
  orderId: number | null
}

export interface SeckillEvent {
  id: number
  name: string
  startAt: string
  endAt: string
  state: SeckillState
  items: SeckillItem[]
}

export interface SeckillPageData {
  /** 服务器现在的时间，倒计时用它校准 */
  now: string
  events: SeckillEvent[]
}

export interface BuyResult {
  state: 'DONE' | 'QUEUING' | 'FAILED'
  token: string | null
  orderId: number | null
  message: string | null
}
