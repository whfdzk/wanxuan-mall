<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ApiError, NETWORK_ERROR } from '@/api/request'
import { createOrder, previewPrice } from '@/api/order'
import AddressPicker from '@/components/AddressPicker.vue'
import AppButton from '@/components/AppButton.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import MoneyReceipt from '@/components/MoneyReceipt.vue'
import NavHead from '@/components/NavHead.vue'
import OrderGoods from '@/components/OrderGoods.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import type { BuyItem } from '@/types/cart'
import { unpackItems } from '@/utils/buyItems'
import { yuan } from '@/utils/money'
import { queryText, replace } from '@/utils/nav'
import { receiptOfPreview } from '@/utils/receipt'
import { createSubmitKey } from '@/utils/requestId'
import { toast } from '@/utils/ui'
import { useAddresses } from '@/utils/useAddresses'
import { useLoad } from '@/utils/useLoad'
import { useSubmit } from '@/utils/useSubmit'
import CouponPicker from './CouponPicker.vue'

const user = useUserStore()
const cart = useCartStore()

let items: BuyItem[] = []
let fromCart = false

const remark = ref('')
const sheet = ref<'' | 'address' | 'coupon'>('')
const { addresses, selected: address, loaded: addressLoaded, refresh: loadAddresses } = useAddresses()

/** 一开始让后端挑最省的券；用户自己换过以后，就按用户选的算 */
const autoCoupon = ref(true)
const couponId = ref<number | null>(null)

const { data: price, loading, firstLoading, blockError, error, load } = useLoad(() => previewPrice(items, couponId.value, autoCoupon.value))
const receipt = computed(() => (price.value ? receiptOfPreview(price.value) : null))
const coupon = computed(() => price.value?.coupons.find((c) => c.userCouponId === price.value?.userCouponId))
const usableCount = computed(() => price.value?.coupons.filter((c) => c.usable).length ?? 0)

function chooseCoupon(id: number | null) {
  autoCoupon.value = false
  couponId.value = id
  sheet.value = ''
  load()
}

const submitKey = createSubmitKey()

const { busy, submit } = useSubmit(async () => {
  if (!price.value) return
  if (!address.value) {
    sheet.value = 'address'
    toast('先选一个收货地址')
    return
  }
  const form = {
    items,
    userCouponId: price.value.userCouponId,
    addressId: address.value.id,
    remark: remark.value.trim(),
    fromCart,
    // 把看到的价钱一起交上去，后端再算一遍，对不上就不让下单
    payAmount: price.value.pay,
  }
  try {
    const { orderId } = await createOrder({ ...form, requestId: submitKey.get(form) })
    submitKey.done()
    if (fromCart) cart.refresh()
    replace('/pages/pay/index', { orderId })
  } catch (err) {
    // 网络断了不知道成没成，留着请求号，再点一次后端认得出是同一单。
    // 后端明确说不行（涨价了、没货了），就重新算一次价给用户看。
    if (err instanceof ApiError && err.code !== NETWORK_ERROR) {
      submitKey.done()
      load()
    }
    throw err
  }
})

onLoad((query) => {
  items = unpackItems(queryText(query?.items))
  fromCart = !!query?.fromCart
})
onShow(() => {
  if (!user.isLogin) return
  // 去新增地址再回来，也走这里
  loadAddresses()
  if (!price.value) load()
})
</script>

<template>
  <view>
    <NavHead title="结算" />
    <view class="wrap with-bar">
      <LoginGate tip="登录后才能下单">
        <view class="card where" role="button" @click="sheet = 'address'">
          <LineIcon name="pin" :size="22" />
          <view v-if="address" class="grow">
            <view class="strong">{{ address.name }} {{ address.phone }}</view>
            <view class="muted small">{{ address.detail }}</view>
          </view>
          <text v-else class="grow" :class="addressLoaded ? 'need' : 'muted'">{{ addressLoaded ? '添一个收货地址' : '正在取地址…' }}</text>
          <LineIcon name="next" :size="16" />
        </view>

        <LoadView :loading="firstLoading" :error="blockError" @retry="load">
          <template v-if="price && receipt">
            <view class="card goods">
              <OrderGoods v-for="line in price.lines" :key="line.skuId" :item="line" />
              <view class="remark">
                <text class="small">留言</text>
                <input v-model="remark" class="grow remark-input" maxlength="60" placeholder="想跟摊主说的话，可以不填" />
              </view>
            </view>

            <view class="card between pick-coupon" role="button" @click="sheet = 'coupon'">
              <view class="row coupon-name"><LineIcon name="coupon" /><text class="strong">优惠券</text></view>
              <view class="row coupon-now">
                <text v-if="coupon" class="money">-¥{{ yuan(coupon.save) }}</text>
                <text v-else class="muted small">{{ usableCount ? `有 ${usableCount} 张能用` : '没有能用的' }}</text>
                <LineIcon name="next" :size="16" />
              </view>
            </view>

            <view v-if="error" class="again small" role="button" @click="load">{{ error }}，价钱可能不是最新的，点这里重算</view>
            <MoneyReceipt :data="receipt" :class="{ stale: loading }" />
          </template>
        </LoadView>
      </LoginGate>
    </view>

    <view v-if="user.isLogin && price" class="bottom-bar">
      <view class="grow"><text class="small">应付 </text><text class="money total">¥{{ yuan(price.pay) }}</text></view>
      <AppButton :busy="busy" busy-text="正在下单…" :disabled="loading || !!error" @press="submit()">提交订单</AppButton>
    </view>

    <AddressPicker :show="sheet === 'address'" :addresses="addresses" :selected-id="address?.id ?? null" @choose="(address = $event), (sheet = '')" @close="sheet = ''" />
    <CouponPicker v-if="price" :show="sheet === 'coupon'" :coupons="price.coupons" :selected-id="price.userCouponId" @choose="chooseCoupon" @close="sheet = ''" />
  </view>
</template>

<style scoped>
.where {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.need {
  font-weight: 600;
}

.goods {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.remark {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
}

.remark-input {
  height: 32px;
  font-size: 14px;
}

.pick-coupon {
  cursor: pointer;
}

.coupon-name,
.coupon-now {
  gap: 6px;
}

.again {
  margin-bottom: 10px;
  padding: 8px 10px;
  background: #fbe9e3;
  border-radius: 4px;
  color: var(--price);
  cursor: pointer;
}

.stale {
  opacity: 0.5;
}

.total {
  font-size: 22px;
}
</style>
