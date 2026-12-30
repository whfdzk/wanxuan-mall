<script setup lang="ts">
import type { Coupon } from '@/types/coupon'
import { shortTime } from '@/utils/time'

/** 一张优惠券，右边放什么按钮由外面的插槽决定 */
defineProps<{ coupon: Coupon; dim?: boolean }>()
</script>

<template>
  <view class="ticket" :class="{ dim }">
    <view class="ticket-main">
      <view class="ticket-text">{{ coupon.text }}</view>
      <view class="small one-line">{{ coupon.name }}</view>
      <view class="muted tiny one-line">{{ coupon.scopeText }} · {{ shortTime(coupon.endAt) }} 到期</view>
      <slot name="extra" />
    </view>
    <view class="ticket-side"><slot /></view>
  </view>
</template>

<style scoped>
.ticket {
  position: relative;
  display: flex;
  min-height: 92px;
  margin-bottom: 10px;
  background: var(--card);
  border: 1px solid var(--line);
  border-left: 6px solid var(--yellow);
  border-radius: 5px;
}

.ticket-main {
  flex: 1;
  min-width: 0;
  padding: 12px 12px 11px;
}

.ticket-text {
  color: var(--price);
  font-size: 20px;
  font-weight: 700;
  line-height: 1.35;
}

.ticket-side {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 98px;
  border-left: 1.5px dashed var(--line);
}

/* 撕口：虚线两头各咬掉一个小半圆 */
.ticket-side::before,
.ticket-side::after {
  position: absolute;
  left: -7px;
  width: 12px;
  height: 6px;
  background: var(--bg);
  border: 1px solid var(--line);
  content: '';
}

.ticket-side::before {
  top: -1px;
  border-top: none;
  border-radius: 0 0 7px 7px;
}

.ticket-side::after {
  bottom: -1px;
  border-bottom: none;
  border-radius: 7px 7px 0 0;
}

.ticket.dim {
  border-left-color: #cfcec6;
}

.ticket.dim .ticket-text {
  color: var(--sub);
}
</style>
