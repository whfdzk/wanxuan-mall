<script setup lang="ts">
import { computed } from 'vue'
import type { LineDiscount } from '@/api/types'
import { money } from '@/utils/format'
import ReceiptPaper from './ReceiptPaper.vue'

/** 小票上的一件商品。试算结果和订单的字段名不一样，外面先换成这个样子再传进来 */
export interface BillLine {
  key: number
  title: string
  specText: string
  price: number
  quantity: number
  origin: number
  discounts: LineDiscount[]
  pay: number
}

export interface BillStep {
  rule: string
  text: string
  amount: number
}

const props = withDefaults(
  defineProps<{
    title: string
    note?: string
    lines: BillLine[]
    steps: BillStep[]
    origin: number
    discount: number
    pay: number
    payLabel?: string
    refunded?: number
  }>(),
  { note: '', payLabel: '应付', refunded: 0 },
)

/** 第三版才分摊到每件。一件都没分到，又确实有优惠，说明用的是前两版 */
const split = computed(() => props.discount === 0 || props.lines.some((line) => line.discounts.length > 0))
const splitTotal = computed(() =>
  props.lines.reduce((sum, line) => sum + line.discounts.reduce((part, item) => part + item.amount, 0), 0),
)
const balanced = computed(() => splitTotal.value === props.discount)
</script>

<template>
  <ReceiptPaper :title="title" :note="note">
    <ul class="lines">
      <li v-for="line in lines" :key="line.key">
        <p class="name">{{ line.title }}</p>
        <p class="row">
          <span>{{ line.specText }}　{{ money(line.price) }} × {{ line.quantity }}</span>
          <span>{{ money(line.origin) }}</span>
        </p>
        <p v-for="(item, index) in line.discounts" :key="index" class="row cut">
          <span>└ {{ item.rule }}</span>
          <span>-{{ money(item.amount) }}</span>
        </p>
        <p v-if="line.discounts.length" class="row own">
          <span>这件实付</span>
          <span>{{ money(line.pay) }}</span>
        </p>
      </li>
    </ul>

    <div class="block">
      <p class="row"><span>商品原价</span><span>{{ money(origin) }}</span></p>
      <p v-for="(step, index) in steps" :key="index" class="row cut">
        <span>{{ step.text }}　{{ step.rule }}</span>
        <span>-{{ money(step.amount) }}</span>
      </p>
      <p v-if="steps.length" class="row"><span>一共优惠</span><span>-{{ money(discount) }}</span></p>
    </div>

    <p class="row total"><span>{{ payLabel }}</span><strong>¥{{ money(pay) }}</strong></p>
    <p v-if="refunded" class="row refunded"><span>已退款</span><span>-{{ money(refunded) }}</span></p>

    <p v-if="!split" class="check">这一版没有把优惠分到每一件，退一部分时算不准该退多少</p>
    <p v-else-if="discount > 0" class="check" :class="{ wrong: !balanced }">
      {{ balanced ? '每件分到的优惠加起来，和一共优惠一分不差' : `分到每件的加起来是 ${money(splitTotal)}，和一共优惠对不上` }}
    </p>
  </ReceiptPaper>
</template>

<style scoped>
.lines {
  margin: 0;
  padding: 0;
  list-style: none;
}

.lines li + li {
  margin-top: 10px;
}

.name {
  overflow: hidden;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.row span:last-child {
  flex: none;
}

.cut {
  color: var(--gj-price);
}

.own {
  margin-top: 2px;
  font-weight: 600;
}

.block {
  margin-top: 12px;
  padding: 10px 0;
  border-top: 1px dashed #b5b4ac;
  border-bottom: 1px dashed #b5b4ac;
}

.total {
  align-items: baseline;
  padding-top: 10px;
}

.total strong {
  font-family: var(--gj-font-price);
  font-size: 26px;
  line-height: 1.3;
}

.refunded {
  color: var(--gj-sub);
}

.check {
  margin-top: 10px;
  color: var(--gj-sub);
  font-size: 12px;
  text-align: center;
}

.wrong {
  color: var(--gj-price);
}
</style>
