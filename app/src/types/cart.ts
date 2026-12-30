export interface CartItem {
  id: number
  skuId: number
  productId: number
  title: string
  specText: string
  art: string
  color: string
  price: number
  finalPrice: number
  quantity: number
  stock: number
  checked: boolean
  /** false 是下架或者没货了 */
  valid: boolean
}

/** 要买哪个规格、几件。算价和下单都用它 */
export interface BuyItem {
  skuId: number
  quantity: number
}
