<script setup lang="ts">
import { watch } from 'vue'
import { onLaunch } from '@dcloudio/uni-app'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { goLogin } from '@/utils/nav'
import { AUTH_LOST } from '@/utils/session'

const user = useUserStore()
const cart = useCartStore()

onLaunch(() => {
  user.restore()

  // 任何接口返回 401 都会发这个通知（见 api/request.ts）。
  // 放在这里统一处理，页面里就不用每次都写“没登录怎么办”。
  uni.$on(AUTH_LOST, () => {
    user.clear()
    goLogin()
  })
})

// 登录了就去取购物车，好在底部图标上显示件数；退出了就清空，别让下一个人看到
watch(
  () => user.isLogin,
  (isLogin) => (isLogin ? cart.refresh() : cart.clear()),
  { immediate: true },
)
</script>

<style>
@import './styles/base.css';
</style>
