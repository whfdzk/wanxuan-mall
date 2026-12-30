import { shipOrder } from '@/api/orders'
import type { AdminOrder } from '@/api/types'
import { confirmDanger, useAction } from '@/composables/useAction'

/** 列表和详情都能发货，做一处 */
export function useShip(after: () => void) {
  const { busy, run } = useAction()

  async function ship(order: AdminOrder) {
    if (!(await confirmDanger('发货', `订单 ${order.orderNo} 标成已发货，不能撤回。`, '发货'))) return
    const ok = await run(async () => {
      await shipOrder(order.id)
      return '已发货'
    })
    if (ok) after()
  }

  return { busy, ship }
}
