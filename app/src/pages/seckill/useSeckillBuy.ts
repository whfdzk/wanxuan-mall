import { ref } from 'vue'
import { ApiError, NETWORK_ERROR } from '@/api/request'
import { buySeckill, fetchSeckillResult } from '@/api/seckill'
import type { BuyResult, SeckillItem } from '@/types/seckill'
import { newRequestId } from '@/utils/requestId'
import { errorText } from '@/utils/ui'
import { usePolling } from '@/utils/usePolling'

const TOKEN_KEY = 'wanxuan_seckill_tokens'

/** 排队号存在本地：排队时不小心刷新了页面，回来还能接着问结果 */
function tokens(): Record<number, string> {
  return uni.getStorageSync(TOKEN_KEY) || {}
}

function saveToken(itemId: number, token: string | null) {
  const all = tokens()
  if (token) all[itemId] = token
  else delete all[itemId]
  uni.setStorageSync(TOKEN_KEY, all)
}

export type BuyPhase = 'idle' | 'sending' | 'queuing' | 'done' | 'failed'

/**
 * 抢一件商品的全过程：发请求 → 可能要排队 → 每秒问一次 → 抢到或没抢到。
 * 每次有了结果都会调用 onResult，让页面去刷新剩余件数。
 */
export function useSeckillBuy(onResult: () => void) {
  const phase = ref<BuyPhase>('idle')
  const item = ref<SeckillItem | null>(null)
  const message = ref('')
  const orderId = ref<number | null>(null)

  // 每件商品一个请求号。网断了再点一次用的还是同一个，后端就不会当成抢两次
  const requestIds = new Map<number, string>()

  const polling = usePolling(async () => {
    const asking = item.value?.id ?? 0
    const token = tokens()[asking]
    if (!token) return true
    const result = await fetchSeckillResult(token)
    // 等结果的时候用户可能又点了另一件，这个结果就不是现在这件的了
    if (result.state === 'QUEUING' || item.value?.id !== asking) return false
    settle(result)
    return true
  }, 1000)

  /** 后端给了结果，看是哪一种 */
  function settle(result: BuyResult) {
    if (!item.value) return
    const id = item.value.id
    if (result.state === 'QUEUING') {
      saveToken(id, result.token)
      phase.value = 'queuing'
      polling.start()
      return
    }
    saveToken(id, null)
    requestIds.delete(id)
    phase.value = result.state === 'DONE' ? 'done' : 'failed'
    message.value = result.message ?? ''
    orderId.value = result.orderId
    onResult()
  }

  async function buy(target: SeckillItem, addressId: number) {
    if (phase.value === 'sending') return
    item.value = target
    phase.value = 'sending'
    const requestId = requestIds.get(target.id) ?? newRequestId()
    requestIds.set(target.id, requestId)
    try {
      settle(await buySeckill(target.id, requestId, addressId))
    } catch (err) {
      phase.value = 'failed'
      message.value = errorText(err)
      // 只有网络断了才留着请求号；后端明确拒绝的，下次是新的一次
      const offline = err instanceof ApiError && err.code === NETWORK_ERROR
      if (offline) message.value += '。再点一次“抢”也不会重复下单'
      else requestIds.delete(target.id)
    }
  }

  /** 页面刷新过，接着等结果。本地没有排队号就返回 false */
  function resume(target: SeckillItem): boolean {
    if (!tokens()[target.id]) return false
    item.value = target
    phase.value = 'queuing'
    polling.start()
    return true
  }

  /** 关掉面板。排队还在继续，之后点那件商品能再打开 */
  function close() {
    polling.stop()
    phase.value = 'idle'
  }

  return { phase, item, message, orderId, buy, resume, close }
}
