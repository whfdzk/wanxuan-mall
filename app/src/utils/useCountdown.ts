import { onBeforeUnmount, ref, watch } from 'vue'
import { serverNow } from './serverClock'
import { parseTime } from './time'

/** 倒计时：给一个截止时间，返回还剩几秒。没有截止时间时是 null */
export function useCountdown(getDeadline: () => string | null | undefined, onTimeout?: () => void) {
  const left = ref<number | null>(null)
  let timer: ReturnType<typeof setInterval> | undefined

  function refresh() {
    const deadline = getDeadline()
    // 每次都拿截止时间减服务器时间，而不是自己减一：
    // 手机锁屏时定时器会停，自己减一的话回来就不准了
    left.value = deadline ? Math.max(0, Math.ceil((parseTime(deadline) - serverNow()) / 1000)) : null
  }

  function tick() {
    refresh()
    if (left.value === 0) {
      clearInterval(timer)
      onTimeout?.()
    }
  }

  watch(
    getDeadline,
    () => {
      clearInterval(timer)
      refresh()
      // 一开始就已经超时的不用计时，也不触发 onTimeout，免得“超时就刷新”变成无限刷新
      if (left.value) timer = setInterval(tick, 1000)
    },
    { immediate: true },
  )
  onBeforeUnmount(() => clearInterval(timer))

  return left
}
