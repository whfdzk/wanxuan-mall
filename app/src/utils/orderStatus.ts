import type { Order, OrderStatus } from '@/types/order'

/** 订单列表上面的几个页签，空字符串是全部 */
export const ORDER_TABS: { key: OrderStatus | ''; name: string }[] = [
  { key: '', name: '全部' },
  { key: 'UNPAID', name: '待付款' },
  { key: 'PAID', name: '待发货' },
  { key: 'SHIPPED', name: '待收货' },
  { key: 'DONE', name: '已完成' },
]

/** 这几种状态的订单可以退款，而且要有还没退完的 */
export function canRefund(order: Order): boolean {
  return ['PAID', 'SHIPPED', 'DONE'].includes(order.status) && order.items.some((i) => i.refundedQty < i.quantity)
}

/** 状态下面的一句说明 */
export function statusTip(order: Order): string {
  switch (order.status) {
    case 'UNPAID':
      return '超时没付会自动关单，货会放回架子上'
    case 'PAID':
      return '摊主在打包了'
    case 'SHIPPED':
      return '在路上了，收到后点一下确认'
    case 'DONE':
      return '货已收到，有问题还可以退'
    case 'CLOSED':
      return order.closeReason || '这一单已经关闭'
    case 'REFUNDED':
      return '钱已经全部原路退回'
  }
}
