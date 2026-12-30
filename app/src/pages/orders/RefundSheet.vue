<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { previewRefund, refundOrder } from '@/api/order'
import AppButton from '@/components/AppButton.vue'
import BaseSheet from '@/components/BaseSheet.vue'
import OrderGoods from '@/components/OrderGoods.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import type { Order, OrderItem } from '@/types/order'
import { yuan2 } from '@/utils/money'
import { confirmBox, toast } from '@/utils/ui'
import { useLoad } from '@/utils/useLoad'
import { useSubmit } from '@/utils/useSubmit'

const props = defineProps<{ order: Order }>()
const emit = defineEmits<{ close: []; refunded: [] }>()

const leftOf = (i: OrderItem) => i.quantity - i.refundedQty
const refundable = computed(() => props.order.items.filter((i) => leftOf(i) > 0))

/** 每件商品退几件，键是订单里那一行的编号 */
const counts = reactive<Record<number, number>>({})
// 整单只剩一件能退时，直接替用户选上
if (refundable.value.length === 1 && leftOf(refundable.value[0]) === 1) counts[refundable.value[0].id] = 1

const chosen = computed(() =>
  refundable.value.filter((i) => counts[i.id] > 0).map((i) => ({ orderItemId: i.id, quantity: counts[i.id] })),
)

// 退多少由后端算：享受过满减和券的商品，要按它当时实际付的钱退，不是按标价
const { data: result, loading, error, load } = useLoad(() => previewRefund(props.order.id, chosen.value))

let timer: ReturnType<typeof setTimeout> | undefined
watch(
  chosen,
  () => {
    clearTimeout(timer)
    if (chosen.value.length) timer = setTimeout(load, 200)
    else result.value = null
  },
  { immediate: true },
)

const titleOf = (itemId: number) => props.order.items.find((i) => i.id === itemId)?.title ?? ''

const { busy, submit } = useSubmit(async () => {
  if (!result.value) return
  const items = chosen.value
  if (!(await confirmBox('确认退款', `退 ¥${yuan2(result.value.amount)}，原路退回，退了就不能撤销。`, '退款'))) return
  await refundOrder(props.order.id, items)
  toast('退好了')
  emit('refunded')
})
</script>

<template>
  <BaseSheet show title="退哪几件" @close="emit('close')">
    <view v-for="i in refundable" :key="i.id" class="back-one">
      <OrderGoods :item="i">
        <view class="between back-count">
          <text class="muted small">最多退 {{ leftOf(i) }} 件</text>
          <QtyStepper :value="counts[i.id] ?? 0" :min="0" :max="leftOf(i)" @update="counts[i.id] = $event" />
        </view>
      </OrderGoods>
    </view>

    <view v-if="!chosen.length" class="muted small">点加号选退几件，下面会马上算出退多少钱。</view>
    <text v-else-if="error" class="link" role="button" @click="load">{{ error }}，点这里重试</text>
    <view v-else-if="result" class="calc" :class="{ stale: loading }">
      <view v-for="line in result.lines" :key="line.orderItemId" class="calc-line">
        <view class="between"><text class="grow one-line">{{ titleOf(line.orderItemId) }} × {{ line.quantity }}</text><text class="mono strong">{{ yuan2(line.amount) }}</text></view>
        <view class="muted small">{{ line.detail }}</view>
      </view>
      <view class="between calc-total"><text class="strong">一共退</text><text class="money calc-money">¥{{ yuan2(result.amount) }}</text></view>
    </view>
    <view v-else class="bone calc-bone" />

    <template #footer>
      <AppButton class="grow" :busy="busy" busy-text="正在退…" :disabled="!chosen.length || !result || loading || !!error" @press="submit()">
        {{ chosen.length && result ? `退 ¥${yuan2(result.amount)}` : '先选退几件' }}
      </AppButton>
    </template>
  </BaseSheet>
</template>

<style scoped>
.back-one {
  margin-bottom: 16px;
}

.back-count {
  margin-top: 8px;
}

.calc {
  padding: 10px 12px;
  background: var(--yellow-pale);
  border-radius: 4px;
}

.calc.stale {
  opacity: 0.5;
}

.calc-line {
  padding-bottom: 8px;
}

.calc-total {
  padding-top: 8px;
  border-top: 1.5px dashed #d9c883;
}

.calc-money {
  font-size: 20px;
}

.calc-bone {
  height: 88px;
}
</style>
