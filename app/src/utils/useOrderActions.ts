import { cancelOrder, confirmOrder } from '@/api/order'
import { confirmBox, toast } from './ui'
import { useSubmit } from './useSubmit'

/** 取消和确认收货，订单列表和详情页都用。做完会调用 onChanged 去刷新 */
export function useOrderActions(onChanged: () => void) {
  const { busy: canceling, submit: cancel } = useSubmit(async (id: number) => {
    if (!(await confirmBox('取消这一单', '货会放回架子上，用掉的券也会还给你。', '取消订单'))) return
    await cancelOrder(id)
    toast('已经取消')
    onChanged()
  })

  const { busy: confirming, submit: receive } = useSubmit(async (id: number) => {
    if (!(await confirmBox('确认收货', '东西拿到手了再点。', '收到了'))) return
    await confirmOrder(id)
    toast('好嘞，这一单完成了')
    onChanged()
  })

  return { canceling, cancel, confirming, receive }
}
