<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { previewPrice } from '@/api/order'
import AppButton from '@/components/AppButton.vue'
import BaseSheet from '@/components/BaseSheet.vue'
import CheckMark from '@/components/CheckMark.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import MoneyReceipt from '@/components/MoneyReceipt.vue'
import NavHead from '@/components/NavHead.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { packItems } from '@/utils/buyItems'
import { yuan } from '@/utils/money'
import { go } from '@/utils/nav'
import { receiptOfPreview } from '@/utils/receipt'
import { confirmBox } from '@/utils/ui'
import { useLoad } from '@/utils/useLoad'
import CartLine from './CartLine.vue'

const cart = useCartStore()
const user = useUserStore()
const showReceipt = ref(false)

/** 勾了哪些、各几件。它一变就重新算价 */
const buying = computed(() => cart.checked.map((i) => ({ skuId: i.skuId, quantity: i.quantity })))
const buyingText = computed(() => packItems(buying.value))
const pieces = computed(() => buying.value.reduce((sum, i) => sum + i.quantity, 0))

// 价格一律让后端算：满减、打折、券叠在一起的规则只有一份，页面自己再算一遍早晚会对不上
const { data: price, loading: pricing, error: priceError, load: loadPrice } = useLoad(() => previewPrice(buying.value, null, true))
const receipt = computed(() => (price.value ? receiptOfPreview(price.value) : null))

let timer: ReturnType<typeof setTimeout> | undefined
function calculate(delay: number) {
  clearTimeout(timer)
  if (!buying.value.length) {
    price.value = null
    showReceipt.value = false
    return
  }
  timer = setTimeout(loadPrice, delay)
}

// 连点加号时等停手了再算，不用每点一下算一次
watch(buyingText, () => calculate(250))

onShow(async () => {
  cart.showBadge()
  if (!user.isLogin) return
  await cart.refresh()
  // 东西没变，但活动可能换了，回到这页时也重新算一次
  calculate(0)
})

async function removeChecked() {
  const ids = cart.checked.map((i) => i.id)
  if (await confirmBox('删掉选中的', `一共 ${ids.length} 种商品。`, '删掉')) cart.remove(ids)
}

function checkout() {
  go('/pages/checkout/index', { items: buyingText.value, fromCart: 1 })
}
</script>

<template>
  <view>
    <NavHead title="购物车" :can-back="false">
      <template #right>
        <view v-if="user.isLogin && cart.checked.length" class="link" role="button" @click="removeChecked"><LineIcon name="trash" :size="15" />删掉选中的</view>
      </template>
    </NavHead>

    <view class="wrap with-bar">
      <LoginGate tip="登录后就能看到购物车">
        <LoadView
          :loading="!cart.loaded && !cart.error"
          :error="cart.loaded ? '' : cart.error"
          :empty="!cart.items.length"
          empty-text="购物车是空的"
          empty-tip="去摊位上转转，看中的先放进来"
          @retry="cart.refresh()"
        >
          <template #action><AppButton small @press="go('/pages/home/index')">去逛逛</AppButton></template>

          <view v-if="cart.valid.length" class="card lines"><CartLine v-for="item in cart.valid" :key="item.id" :item="item" /></view>

          <view v-if="cart.invalid.length" class="card lines">
            <view class="between dead-head">
              <text class="strong">买不了的</text>
              <text class="link" role="button" @click="cart.remove(cart.invalid.map((i) => i.id))">清掉这些</text>
            </view>
            <CartLine v-for="item in cart.invalid" :key="item.id" :item="item" />
          </view>
        </LoadView>
      </LoginGate>
    </view>

    <view v-if="user.isLogin && cart.valid.length" class="bottom-bar">
      <view class="pick-all" role="checkbox" :aria-checked="cart.allChecked" @click="cart.setAllChecked(!cart.allChecked)">
        <CheckMark :on="cart.allChecked" /><text class="small">全选</text>
      </view>
      <view class="grow sum" @click="showReceipt = !!receipt">
        <template v-if="!buying.length"><text class="muted small">先勾几件</text></template>
        <text v-else-if="priceError" class="link" role="button" @click.stop="loadPrice">没算出价钱，点这里重试</text>
        <template v-else-if="price">
          <view class="sum-pay" :class="{ stale: pricing }"><text class="small">到手 </text><text class="money sum-big">¥{{ yuan(price.pay) }}</text></view>
          <view v-if="price.discount" class="link sum-off">共省 ¥{{ yuan(price.discount) }}，看怎么算的<LineIcon name="next" :size="11" /></view>
        </template>
        <text v-else class="muted small">正在算…</text>
      </view>
      <AppButton :disabled="!buying.length" @press="checkout">结算({{ pieces }})</AppButton>
    </view>

    <BaseSheet :show="showReceipt && !!receipt" title="这样算出来的" @close="showReceipt = false">
      <MoneyReceipt v-if="receipt" :data="receipt" title="万选 · 先算给你看" pay-label="到手" />
      <view class="muted small">已经按最省的一张券算了，结算时可以换。</view>
    </BaseSheet>
  </view>
</template>

<style scoped>
.lines {
  padding: 2px 12px;
}

.dead-head {
  padding: 10px 0 2px;
}

.pick-all {
  display: flex;
  flex: none;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.sum {
  text-align: right;
  cursor: pointer;
}

.sum-pay {
  line-height: 1.3;
}

.sum-pay.stale {
  opacity: 0.45;
}

.sum-big {
  font-size: 20px;
}

.sum-off {
  font-size: 12px;
}
</style>
