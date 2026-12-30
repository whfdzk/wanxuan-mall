<script setup lang="ts">
import { computed } from 'vue'
import AppButton from '@/components/AppButton.vue'
import OrderGoods from '@/components/OrderGoods.vue'
import ProductArt from '@/components/ProductArt.vue'
import type { Order } from '@/types/order'
import { yuan } from '@/utils/money'
import { go } from '@/utils/nav'
import { shortTime } from '@/utils/time'
import { useOrderActions } from '@/utils/useOrderActions'

const props = defineProps<{ order: Order }>()
const emit = defineEmits<{ changed: [] }>()

const pieces = computed(() => props.order.items.reduce((sum, i) => sum + i.quantity, 0))
const { canceling, cancel, confirming, receive } = useOrderActions(() => emit('changed'))
</script>

<template>
  <view class="card" role="button" @click="go('/pages/orders/detail', { id: order.id })">
    <view class="between oc-head">
      <text class="muted small">{{ shortTime(order.createdAt) }}<text v-if="order.type !== 'NORMAL'" class="oc-kill">秒杀</text></text>
      <text class="strong" :class="{ urgent: order.status === 'UNPAID' }">{{ order.statusText }}</text>
    </view>

    <OrderGoods v-if="order.items.length === 1" :item="order.items[0]" />
    <!-- 买了好几种就只排小图，列表里一屏能多看几单 -->
    <view v-else class="oc-pics">
      <view v-for="i in order.items.slice(0, 4)" :key="i.id" class="oc-pic"><ProductArt :art="i.art" :color="i.color" :id="i.productId" /></view>
      <text v-if="order.items.length > 4" class="muted small">等 {{ order.items.length }} 种</text>
    </view>

    <view class="between oc-foot">
      <text class="small">共 {{ pieces }} 件，实付 <text class="strong">¥{{ yuan(order.payAmount) }}</text><text v-if="order.refunded" class="muted">，已退 ¥{{ yuan(order.refunded) }}</text></text>
    </view>
    <view v-if="order.status === 'UNPAID' || order.status === 'SHIPPED'" class="oc-actions">
      <AppButton v-if="order.status === 'UNPAID'" kind="plain" small :busy="canceling" @press="cancel(order.id)">取消</AppButton>
      <AppButton v-if="order.status === 'UNPAID'" small @press="go('/pages/pay/index', { orderId: order.id })">去付款</AppButton>
      <AppButton v-if="order.status === 'SHIPPED'" small :busy="confirming" @press="receive(order.id)">确认收货</AppButton>
    </view>
  </view>
</template>

<style scoped>
.oc-head {
  margin-bottom: 10px;
}

.oc-kill {
  margin-left: 6px;
  padding: 1px 5px;
  background: var(--ink);
  border-radius: 3px;
  color: var(--yellow);
  font-size: 11px;
}

.urgent {
  color: var(--price);
}

.oc-pics {
  display: flex;
  align-items: center;
  gap: 8px;
}

.oc-pic {
  width: 64px;
}

.oc-foot {
  margin-top: 10px;
}

.oc-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}
</style>
