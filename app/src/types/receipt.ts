import type { LineDiscount } from './price'

/** 小票上的一件商品。结算页和订单页的数据字段不完全一样，先整理成这个样子再画 */
export interface ReceiptLine {
  key: number
  title: string
  specText: string
  price: number
  quantity: number
  origin: number
  discounts: LineDiscount[]
  pay: number
}

export interface ReceiptStep {
  rule: string
  text: string
  amount: number
}

export interface ReceiptData {
  lines: ReceiptLine[]
  steps: ReceiptStep[]
  origin: number
  pay: number
  refunded: number
}
