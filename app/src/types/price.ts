/** 一笔优惠分到某件商品上的钱 */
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
  /** 只有第三版算价会给 */
  discounts: LineDiscount[]
  pay: number
}

/** 小票上从上到下的一笔优惠 */
export interface PriceStep {
  rule: string
  text: string
  amount: number
}

export interface PriceCoupon {
  userCouponId: number
  name: string
  text: string
  usable: boolean
  /** 不能用的原因 */
  reason: string | null
  /** 能省多少 */
  save: number
  endAt: string
}

export interface PricePreview {
  version: number
  origin: number
  discount: number
  pay: number
  userCouponId: number | null
  lines: PriceLine[]
  steps: PriceStep[]
  coupons: PriceCoupon[]
}
