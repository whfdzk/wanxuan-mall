import { onBeforeUnmount } from 'vue'
import { onShow } from '@dcloudio/uni-app'

/**
 * 组件里用的 onShow。
 *
 * 框架会把组件里写的 onShow 挂到整个页面上，组件被 v-if 拿掉以后，它还会照样触发，
 * 于是看不见的组件也在偷偷发请求。这里记一下组件还在不在，不在了就不执行。
 */
export function useShow(action: () => void) {
  let alive = true
  onShow(() => {
    if (alive) action()
  })
  onBeforeUnmount(() => {
    alive = false
  })
}
