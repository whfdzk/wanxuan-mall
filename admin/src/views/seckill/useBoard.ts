import { onBeforeUnmount, ref, shallowRef, watch, type Ref } from 'vue'
import { fetchBoard } from '@/api/seckill'
import type { SeckillBoard } from '@/api/types'

/**
 * 看板的数据，每秒刷新一次。
 * 不用 setInterval：后端忙的时候一次请求可能超过一秒，定时器不管这些，照样每秒再发一个，
 * 请求会越堆越多，压测时等于自己给自己添乱。这里是上一次回来以后，再等一秒发下一次。
 */
export function useBoard(itemId: Ref<number | null>) {
  const board = shallowRef<SeckillBoard | null>(null)
  const error = ref('')
  const auto = ref(true)
  const updatedAt = ref<Date | null>(null)
  let timer = 0
  let alive = true
  let round = 0

  async function refresh(): Promise<void> {
    window.clearTimeout(timer)
    const id = itemId.value
    if (id === null) return
    const mine = ++round
    try {
      const result = await fetchBoard(id)
      // 等的时候换了商品，这份就不要了
      if (mine !== round) return
      board.value = result
      updatedAt.value = new Date()
      error.value = ''
    } catch (e) {
      if (mine !== round) return
      // 偶尔失败一次就留着旧数字，只在旁边提示，屏幕不要突然空掉
      error.value = (e as Error).message
    }
    schedule()
  }

  function schedule() {
    window.clearTimeout(timer)
    if (alive && auto.value) timer = window.setTimeout(tick, 1000)
  }

  function tick() {
    // 切到别的标签页时没人看，先不发请求，回来再继续
    if (document.hidden) schedule()
    else void refresh()
  }

  watch(
    itemId,
    () => {
      board.value = null
      error.value = ''
      void refresh()
    },
    { immediate: true },
  )
  watch(auto, schedule)

  onBeforeUnmount(() => {
    alive = false
    window.clearTimeout(timer)
  })

  return { board, error, auto, updatedAt, refresh }
}
