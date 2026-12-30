<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchOrder } from '@/api/orders'
import EmptyHint from '@/components/EmptyHint.vue'
import ReceiptBill, { type BillStep } from '@/components/ReceiptBill.vue'
import StatusTag from '@/components/StatusTag.vue'
import { useLoader } from '@/composables/useLoader'
import { fullTime } from '@/utils/date'
import { ORDER_STATUS, ORDER_TYPE } from '@/utils/dict'
import OrderItems from './OrderItems.vue'
import OrderTimeline from './OrderTimeline.vue'
import RefundDialog from './RefundDialog.vue'
import RefundRecords from './RefundRecords.vue'
import { useShip } from './useShip'

const route = useRoute()
const { data: order, loading, error, load } = useLoader(() => fetchOrder(Number(route.params.id)))
watch(
  () => route.params.id,
  (id) => {
    if (id) void load()
  },
  { immediate: true },
)

const { busy, ship } = useShip(load)
const refunding = ref(false)

const canRefund = computed(
  () =>
    order.value !== null &&
    ['PAID', 'SHIPPED', 'DONE'].includes(order.value.status) &&
    order.value.items.some((item) => item.refundedQty < item.quantity),
)

const lines = computed(() => (order.value?.items ?? []).map((item) => ({ ...item, key: item.id, pay: item.payAmount })))

/** 订单里只存了每件分到多少，把同一条规则的加起来，就是小票上那一笔 */
const steps = computed<BillStep[]>(() => {
  const totals = new Map<string, number>()
  for (const item of order.value?.items ?? []) {
    for (const cut of item.discounts) totals.set(cut.rule, (totals.get(cut.rule) ?? 0) + cut.amount)
  }
  return [...totals].map(([rule, amount]) => ({ rule, text: '优惠', amount }))
})
</script>

<template>
  <section v-if="error && !order" class="sheet">
    <EmptyHint error title="订单没有加载出来" :detail="error" @retry="load" />
  </section>
  <div v-else v-loading="loading && !order" class="order">
    <template v-if="order">
      <div class="left">
        <section class="sheet head">
          <div class="line">
            <StatusTag :status="ORDER_STATUS[order.status]" />
            <strong class="num">{{ order.orderNo }}</strong>
            <span class="muted">{{ ORDER_TYPE[order.type] }}订单</span>
            <span class="spacer" />
            <el-button v-if="canRefund" @click="refunding = true">退款</el-button>
            <el-button v-if="order.status === 'PAID'" type="primary" :loading="busy" @click="ship(order)">发货</el-button>
          </div>
          <dl>
            <dt>下单手机</dt>
            <dd class="num">{{ order.phone }}</dd>
            <dt>收货</dt>
            <dd>{{ order.receiver }}</dd>
            <dt>留言</dt>
            <dd>{{ order.remark || '没有' }}</dd>
            <template v-if="order.status === 'UNPAID'">
              <dt>付款截止</dt>
              <dd class="num">{{ fullTime(order.expireAt) }}，过了会自动关单、还库存</dd>
            </template>
            <template v-if="order.closeReason">
              <dt>关单原因</dt>
              <dd>{{ order.closeReason }}</dd>
            </template>
          </dl>
        </section>
        <OrderItems :items="order.items" />
        <RefundRecords v-if="order.refunds.length" :refunds="order.refunds" :items="order.items" />
        <OrderTimeline :logs="order.logs" />
      </div>

      <div class="right">
        <ReceiptBill
          title="万选"
          :note="fullTime(order.createdAt)"
          :lines="lines"
          :steps="steps"
          :origin="order.originAmount"
          :discount="order.discount"
          :pay="order.payAmount"
          :pay-label="order.paidAt ? '实付' : '应付'"
          :refunded="order.refunded"
        />
        <p v-if="order.couponName" class="muted small coupon">用了优惠券：{{ order.couponName }}</p>
      </div>

      <RefundDialog v-model="refunding" :order="order" @done="load" />
    </template>
  </div>
</template>

<style scoped>
.order {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 28px;
  align-items: start;
  min-height: 400px;
}

.left {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.head {
  padding: 16px 20px;
}

.line {
  display: flex;
  align-items: center;
  gap: 12px;
}

.line .el-button + .el-button {
  margin-left: 0;
}

.line strong {
  font-size: 16px;
}

dl {
  display: grid;
  grid-template-columns: 72px 1fr;
  gap: 6px 12px;
  margin: 14px 0 0;
  font-size: 13px;
}

dt {
  color: var(--gj-sub);
}

dd {
  margin: 0;
}

.coupon {
  margin-top: 12px;
  text-align: center;
}
</style>
