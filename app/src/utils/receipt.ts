import type { Order } from '@/types/order'
import type { PricePreview } from '@/types/price'
import type { ReceiptData, ReceiptStep } from '@/types/receipt'

/** 算价结果 → 小票 */
export function receiptOfPreview(p: PricePreview): ReceiptData {
  return {
    lines: p.lines.map((l) => ({ ...l, key: l.skuId })),
    steps: p.steps,
    origin: p.origin,
    pay: p.pay,
    refunded: 0,
  }
}

/** 订单 → 小票 */
export function receiptOfOrder(order: Order): ReceiptData {
  return {
    lines: order.items.map((i) => ({ ...i, key: i.id, pay: i.payAmount })),
    steps: stepsOfOrder(order),
    origin: order.originAmount,
    pay: order.payAmount,
    refunded: order.refunded,
  }
}

/** 订单里只存了每件商品分到的优惠，把同一个活动的加起来，就是整单的那一笔 */
function stepsOfOrder(order: Order): ReceiptStep[] {
  const sums = new Map<string, number>()
  for (const item of order.items) {
    for (const d of item.discounts) sums.set(d.rule, (sums.get(d.rule) ?? 0) + d.amount)
  }
  // 前两版算价不分摊到每件，这里就是空的，只写一个总数
  if (!sums.size && order.discount > 0) return [{ rule: '优惠', text: '活动和券', amount: order.discount }]
  return [...sums].map(([rule, amount]) => ({ rule, text: '', amount }))
}
