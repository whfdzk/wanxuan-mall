<script setup lang="ts">
import BaseSheet from '@/components/BaseSheet.vue'
import CouponTicket from '@/components/CouponTicket.vue'
import ClaimButton from '@/components/ClaimButton.vue'
import type { Coupon } from '@/types/coupon'

/** 这件商品能用的券 */
defineProps<{ show: boolean; coupons: Coupon[] }>()
const emit = defineEmits<{ close: []; claimed: [] }>()
</script>

<template>
  <BaseSheet :show="show" title="能用的券" @close="emit('close')">
    <CouponTicket v-for="c in coupons" :key="c.id" :coupon="c">
      <ClaimButton :coupon="c" @claimed="emit('claimed')" />
    </CouponTicket>
    <view class="muted small">领了以后，结算时会自动挑最省的一张。</view>
  </BaseSheet>
</template>
