<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { confirmMockPay, createPay } from '@/api/order'
import AppButton from '@/components/AppButton.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import NavHead from '@/components/NavHead.vue'
import { useUserStore } from '@/stores/user'
import { yuan2 } from '@/utils/money'
import { go, replace } from '@/utils/nav'
import { clockText } from '@/utils/time'
import { useCountdown } from '@/utils/useCountdown'
import { useLoad } from '@/utils/useLoad'
import { useShow } from '@/utils/useShow'
import { useSubmit } from '@/utils/useSubmit'

const user = useUserStore()
const orderId = ref(0)

const { data: bill, firstLoading, blockError, load } = useLoad(() => createPay(orderId.value))

const step = ref<'waiting' | 'success' | 'failed'>('waiting')
const message = ref('')

const left = useCountdown(
  () => (step.value === 'waiting' ? bill.value?.expireAt : null),
  () => {
    step.value = 'failed'
    message.value = '超过付款时间，订单已经关了，货也放回了架子上。'
  },
)
const timeUp = computed(() => left.value === 0)

const { busy, submit: pay } = useSubmit(async () => {
  if (!bill.value) return
  const result = await confirmMockPay(bill.value.payNo)
  // 付款的同时订单刚好超时关了，后端会把钱退回去，这里要把话说明白
  step.value = result.success ? 'success' : 'failed'
  message.value = result.message
})

const openOrder = () => replace('/pages/orders/detail', { id: orderId.value })

onLoad((query) => {
  orderId.value = Number(query?.orderId)
})
// 没登录会先去登录页，登录完回来再取
useShow(() => {
  if (user.isLogin && !bill.value) load()
})
</script>

<template>
  <view>
    <NavHead title="付款" />
    <view class="wrap">
      <LoginGate tip="登录后才能付款">
        <LoadView v-if="step === 'waiting'" :loading="firstLoading" :error="blockError" @retry="load">
          <template v-if="bill">
            <view class="bill">
              <view class="bill-hole" />
              <view class="muted small two-lines">{{ bill.subject }}</view>
              <view class="bill-money"><text class="bill-yen">¥</text>{{ yuan2(bill.amount) }}</view>
              <view class="row bill-time"><LineIcon name="clock" :size="16" /><text class="small">请在 <text class="mono strong">{{ clockText(left ?? 0) }}</text> 内付完，过时会关单</text></view>
            </view>
            <view class="card channel">
              <LineIcon name="wallet" :size="26" />
              <view class="grow"><view class="strong">模拟付款</view><view class="muted small">这是教学演示，点了不会扣你一分真钱</view></view>
              <LineIcon name="check" />
            </view>
            <AppButton :busy="busy" busy-text="正在确认…" :disabled="timeUp" @press="pay()">确认付款 ¥{{ yuan2(bill.amount) }}</AppButton>
            <AppButton class="later" kind="text" @press="openOrder">先不付，看看订单</AppButton>
            <view class="muted tiny number">付款单号 <text class="mono">{{ bill.payNo }}</text></view>
          </template>
        </LoadView>

        <view v-else class="done">
          <view class="done-mark" :class="step"><LineIcon :name="step === 'success' ? 'check' : 'close'" :size="40" /></view>
          <view class="done-title">{{ step === 'success' ? '付好了' : '没付成' }}</view>
          <view class="muted done-text">{{ message || (step === 'success' ? '摊主马上打包' : '钱没有扣') }}</view>
          <view class="done-ways">
            <AppButton kind="plain" @press="go('/pages/home/index')">接着逛</AppButton>
            <AppButton @press="openOrder">看订单</AppButton>
          </view>
        </view>
      </LoginGate>
    </view>
  </view>
</template>

<style scoped>
/* 一张大价签，写着要付多少 */
.bill {
  position: relative;
  margin-bottom: 12px;
  padding: 34px 20px 22px;
  background: var(--yellow);
  border-radius: 6px;
  clip-path: polygon(34px 0, 100% 0, 100% 100%, 0 100%, 0 34px);
  text-align: center;
}

.bill .muted {
  color: #5c5230;
}

.bill-hole {
  position: absolute;
  top: 24px;
  left: 24px;
  width: 16px;
  height: 16px;
  background: var(--bg);
  border: 2.5px solid var(--ink);
  border-radius: 50%;
}

.bill-money {
  margin: 6px 0 8px;
  font-family: var(--price-font);
  font-size: 44px;
  font-weight: 700;
  line-height: 1.2;
}

.bill-yen {
  margin-right: 3px;
  font-size: 24px;
}

.bill-time {
  justify-content: center;
  gap: 5px;
}

.channel {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.later {
  margin-top: 6px;
}

.number {
  margin-top: 14px;
  text-align: center;
  word-break: break-all;
}

.done {
  padding: 56px 20px;
  text-align: center;
}

.done-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 84px;
  height: 84px;
  margin: 0 auto 16px;
  background: var(--yellow);
  border-radius: 50%;
}

.done-mark.failed {
  background: #e6e5de;
}

.done-title {
  font-size: 22px;
  font-weight: 700;
}

.done-text {
  margin: 6px 0 26px;
}

.done-ways {
  display: flex;
  justify-content: center;
  gap: 12px;
}
</style>
