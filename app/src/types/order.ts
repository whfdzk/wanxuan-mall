import type { BuyItem } from './cart'
import type { LineDiscount } from './price'

export type OrderStatus = 'UNPAID' | 'PAID' | 'SHIPPED' | 'DONE' | 'CLOSED' | 'REFUNDED'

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

export interface OrderLog {
  from: string
  to: string
  note: string
  createdAt: string
}

export interface Order {
  id: number
  orderNo: string
  /** NORMAL 普通订单，其他值是秒杀订单 */
  type: string
  status: OrderStatus
  statusText: string
  originAmount: number
  discount: number
  payAmount: number
  refunded: number
  couponName: string | null
  receiver: string
  remark: string
  closeReason: string | null
  expireAt: string | null
  createdAt: string
  paidAt: string | null
  shippedAt: string | null
  doneAt: string | null
  items: OrderItem[]
  /** 只有详情接口会给 */
  logs?: OrderLog[]
}

export interface CreateOrderForm {
  requestId: string
  items: BuyItem[]
  userCouponId: number | null
  addressId: number
  remark: string
  fromCart: boolean
  /** 页面上显示的应付金额，后端算出来不一样就会拦下 */
  payAmount: number
}

export interface RefundItem {
  orderItemId: number
  quantity: number
}

export interface RefundPreview {
  amount: number
  /** detail 是“这件怎么算出来的”一句话 */
  lines: (RefundItem & { amount: number; detail: string })[]
}

export interface PayBill {
  payNo: string
  subject: string
  amount: number
  expireAt: string
}
