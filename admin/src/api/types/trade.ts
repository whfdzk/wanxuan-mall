import type { OnOff } from './common'

// ---------------- 活动和券 ----------------

export type ScopeType = 'ALL' | 'CATEGORY' | 'PRODUCT'
export type PromotionType = 'DISCOUNT' | 'FULL_CUT'

/** 85 表示八五折 */
export interface DiscountRule {
  rate: number
}

/** 满 full 减 cut，可以有几档 */
export interface FullCutTier {
  full: number
  cut: number
}

export interface PromotionSave {
  name: string
  type: PromotionType
  scopeType: ScopeType
  scopeIds: number[]
  rule: DiscountRule | FullCutTier[]
  startAt: string
  endAt: string
  status: OnOff
}

export interface Promotion extends PromotionSave {
  id: number
  scopeText: string
  text: string
}

export type CouponType = 'CUT' | 'RATE'

export interface CouponSave {
  name: string
  type: CouponType
  /** 满多少能用，0 是无门槛 */
  threshold: number
  cut: number
  rate: number
  /** 打折券最多减多少，0 是不封顶 */
  maxCut: number
  scopeType: ScopeType
  scopeIds: number[]
  total: number
  perUser: number
  startAt: string
  endAt: string
  status: OnOff
}

export interface Coupon extends CouponSave {
  id: number
  scopeText: string
  claimed: number
  used: number
  text: string
}

// ---------------- 算价 ----------------

/** 一笔优惠分到某件商品上是多少 */
export interface LineDiscount {
  rule: string
  amount: number
}

export interface PriceLine {
  skuId: number
  productId: number
  title: string
  specText: string
  art: string
  color: string
  price: number
  quantity: number
  origin: number
  /** 只有第三版会分摊，前两版是空的 */
  discounts: LineDiscount[]
  pay: number
}

export interface PriceStep {
  rule: string
  text: string
  amount: number
}

export interface PriceResult {
  version: number
  origin: number
  discount: number
  pay: number
  lines: PriceLine[]
  steps: PriceStep[]
}

export interface PriceTry {
  items: { skuId: number; quantity: number }[]
  couponId: number | null
}

// ---------------- 订单 ----------------

export type OrderStatus = 'UNPAID' | 'PAID' | 'SHIPPED' | 'DONE' | 'CLOSED' | 'REFUNDED'
export type OrderType = 'NORMAL' | 'SECKILL'

export interface OrderItem {
  id: number
  productId: number
  skuId: number
  title: string
  specText: string
  color: string
  art: string
  price: number
  quantity: number
  origin: number
  discounts: LineDiscount[]
  payAmount: number
  refundedQty: number
  refunded: number
}

export interface AdminOrder {
  id: number
  orderNo: string
  type: OrderType
  status: OrderStatus
  statusText: string
  phone: string
  originAmount: number
  discount: number
  payAmount: number
  refunded: number
  couponName: string | null
  receiver: string
  remark: string
  closeReason: string | null
  expireAt: string
  createdAt: string
  paidAt: string | null
  shippedAt: string | null
  doneAt: string | null
  items: OrderItem[]
}

export interface OrderLog {
  from: string
  to: string
  note: string
  createdAt: string
}

export interface RefundRecord {
  refundNo: string
  amount: number
  /** 库里存的是 JSON 字符串，后端也可能已经解析成数组，两种都接得住 */
  detail: string | RefundItem[]
  operator: string
  createdAt: string
}

export interface OrderDetail extends AdminOrder {
  logs: OrderLog[]
  refunds: RefundRecord[]
}

export interface RefundItem {
  orderItemId: number
  quantity: number
  amount?: number
}

export interface RefundPreview {
  amount: number
  lines: { orderItemId: number; quantity: number; amount: number; detail: string }[]
}

// ---------------- 秒杀 ----------------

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
}

export interface SeckillEvent {
  id: number
  name: string
  startAt: string
  endAt: string
  state: 'COMING' | 'RUNNING' | 'ENDED'
  items: SeckillItem[]
}

export interface SeckillSave {
  name: string
  startAt: string
  endAt: string
  items: { skuId: number; price: number; total: number }[]
}

export interface SeckillBoard {
  item: SeckillItem
  total: number
  dbStock: number
  /** 只有第三版用 Redis 预扣，前两版是 null */
  redisStock: number | null
  waiting: number
  orders: number
  paid: number
  closed: number
  perSecond: { time: string; count: number }[]
  check: { ok: boolean; text: string }
}

export interface ReconcileResult {
  before: number | null
  after: number | null
  fixed: number
  text: string
}
