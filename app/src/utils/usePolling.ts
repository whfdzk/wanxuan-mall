import { onHide, onShow, onUnload } from '@dcloudio/uni-app'

/**
 * 每隔一段时间做一次 task，start 之后才开始，task 返回 true 就停。
 *
 * 用“做完再等”而不是固定每秒发一次：网慢的时候请求不会越堆越多。
 * 页面切到后台、跳走时停下，回来再接着问，不给服务器添没用的压力。
 */
export function usePolling(task: () => Promise<boolean>, interval = 1000) {
  let timer: ReturnType<typeof setTimeout> | undefined
  let visible = true
  let running = false
  let asking = false

  function plan() {
    clearTimeout(timer)
    if (visible && running) timer = setTimeout(tick, interval)
  }

  async function tick() {
    if (asking || !running || !visible) return
    asking = true
    try {
      if (await task()) running = false
    } catch {
      // 偶尔一次没问到不要紧，下一轮接着问
    } finally {
      asking = false
    }
    plan()
  }

  function pause() {
    visible = false
    clearTimeout(timer)
  }

  onShow(() => {
    visible = true
    plan()
  })
  onHide(pause)
  onUnload(pause)

  return {
    start() {
      running = true
      plan()
    },
    stop() {
      running = false
      clearTimeout(timer)
    },
  }
}
