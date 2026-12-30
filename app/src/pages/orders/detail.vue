<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchOrder } from '@/api/order'
import AppButton from '@/components/AppButton.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import MoneyReceipt from '@/components/MoneyReceipt.vue'
import NavHead from '@/components/NavHead.vue'
import OrderGoods from '@/components/OrderGoods.vue'
import { useUserStore } from '@/stores/user'
import type { OrderItem } from '@/types/order'
import { yuan } from '@/utils/money'
import { go } from '@/utils/nav'
import { canRefund, statusTip } from '@/utils/orderStatus'
import { receiptOfOrder } from '@/utils/receipt'
import { clockText } from '@/utils/time'
import { useCountdown } from '@/utils/useCountdown'
import { useLoad } from '@/utils/useLoad'
import { useOrderActions } from '@/utils/useOrderActions'
import { useShow } from '@/utils/useShow'
import RefundSheet from './RefundSheet.vue'
import StatusTrack from './StatusTrack.vue'

const user = useUserStore()
const orderId = ref(0)
const showRefund = ref(false)

const { data: order, firstLoading, blockError, load } = useLoad(() => fetchOrder(orderId.value))
const receipt = computed(() => (order.value ? receiptOfOrder(order.value) : null))
const { canceling, cancel, confirming, receive } = useOrderActions(load)

// 付款时间到了，等一秒再刷新：关单的任务是后端定时跑的，不一定正好这一刻做完
const left = useCountdown(
  () => (order.value?.status === 'UNPAID' ? order.value.expireAt : null),
  () => setTimeout(load, 1000),
)

const hasBar = computed(() => !!order.value && (order.value.status === 'UNPAID' || order.value.status === 'SHIPPED' || canRefund(order.value)))
const refundNote = (i: OrderItem) => (i.refundedQty ? `已退 ${i.refundedQty} 件，¥${yuan(i.refunded)}` : '')

function onRefunded() {
  showRefund.value = false
  load()
}

onLoad((query) => {
  orderId.value = Number(query?.id)
})
useShow(() => {
  if (user.isLogin) load()
})
</script>

<template>
  <view>
    <NavHead title="订单详情" />
    <view class="wrap" :class="{ 'with-bar': hasBar }">
      <LoginGate tip="登录后就能看到订单">
        <LoadView :loading="firstLoading" :error="blockError" @retry="load">
          <template v-if="order && receipt">
            <view class="state">
              <view class="between">
                <text class="state-name marker">{{ order.statusText }}</text>
                <text v-if="order.status === 'UNPAID' && left !== null" class="mono strong">还剩 {{ clockText(left) }}</text>
              </view>
              <view class="muted small">{{ statusTip(order) }}</view>
            </view>

            <StatusTrack :order="order" />

            <view class="card where">
              <LineIcon name="pin" :size="20" />
              <view class="grow small">{{ order.receiver }}<view v-if="order.remark" class="muted">留言：{{ order.remark }}</view></view>
            </view>

            <view class="card goods">
              <view v-for="i in order.items" :key="i.id" role="button" @click="go('/pages/product/index', { id: i.productId, skuId: i.skuId })">
                <OrderGoods :item="i" :note="refundNote(i)" />
              </view>
            </view>

            <MoneyReceipt :data="receipt" title="万选 · 购物小票" :pay-label="order.paidAt ? '实付' : '应付'">
              <view class="slip-meta muted">
                <view>单号 {{ order.orderNo }}</view>
                <view>下单 {{ order.createdAt }}</view>
                <view v-if="order.couponName">用券 {{ order.couponName }}</view>
              </view>
            </MoneyReceipt>
          </template>
        </LoadView>
      </LoginGate>
    </view>

    <view v-if="order && hasBar" class="bottom-bar bar-right">
      <AppButton v-if="canRefund(order)" kind="plain" @press="showRefund = true">申请退款</AppButton>
      <AppButton v-if="order.status === 'UNPAID'" kind="plain" :busy="canceling" @press="cancel(order.id)">取消订单</AppButton>
      <AppButton v-if="order.status === 'UNPAID'" @press="go('/pages/pay/index', { orderId: order.id })">付款 ¥{{ yuan(order.payAmount) }}</AppButton>
      <AppButton v-if="order.status === 'SHIPPED'" :busy="confirming" @press="receive(order.id)">确认收货</AppButton>
    </view>

    <RefundSheet v-if="order && showRefund" :order="order" @close="showRefund = false" @refunded="onRefunded" />
  </view>
</template>

<style scoped>
.state {
  padding: 4px 4px 14px;
}

.state-name {
  margin-bottom: 4px;
  font-size: 22px;
}

.where {
  display: flex;
  gap: 10px;
}

.goods {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.slip-meta {
  margin-top: 8px;
  padding-top: 6px;
  border-top: 1.5px dashed #cbcac1;
  font-size: 12px;
}

.bar-right {
  justify-content: flex-end;
}
</style>
