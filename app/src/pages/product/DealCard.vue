<script setup lang="ts">
import LineIcon from '@/components/LineIcon.vue'
import type { ProductDetail } from '@/types/product'

/** 活动、领券、已选规格，三行 */
defineProps<{ product: ProductDetail; pickedText: string }>()
const emit = defineEmits<{ coupon: []; spec: [] }>()
</script>

<template>
  <view class="card deal-card">
    <view v-if="product.promotions.length" class="deal-row">
      <text class="deal-name muted">活动</text>
      <view class="grow">
        <view v-for="p in product.promotions" :key="p.id" class="deal-line"><text class="promo">{{ p.text }}</text><text class="small one-line">{{ p.name }}</text></view>
      </view>
    </view>
    <view v-if="product.coupons.length" class="deal-row tap" role="button" @click="emit('coupon')">
      <text class="deal-name muted">领券</text>
      <view class="grow deal-coupons"><text v-for="c in product.coupons.slice(0, 3)" :key="c.id" class="promo">{{ c.text }}</text></view>
      <LineIcon name="next" :size="15" />
    </view>
    <view v-if="product.specs.length" class="deal-row tap" role="button" @click="emit('spec')">
      <text class="deal-name muted">已选</text>
      <text class="grow one-line">{{ pickedText }}</text>
      <LineIcon name="next" :size="15" />
    </view>
    <view class="deal-row">
      <text class="deal-name muted">售后</text>
      <text class="grow small">买多件可以只退其中几件，退多少当场算给你看</text>
    </view>
  </view>
</template>

<style scoped>
.deal-card {
  padding-top: 4px;
  padding-bottom: 4px;
}

.deal-row {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 46px;
  padding: 8px 0;
}

.deal-row + .deal-row {
  border-top: 1px solid var(--line);
}

.deal-row.tap {
  cursor: pointer;
}

.deal-name {
  flex: none;
  font-size: 13px;
}

.deal-line {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 2px 0;
}

.deal-coupons {
  display: flex;
  overflow: hidden;
  gap: 6px;
}
</style>
