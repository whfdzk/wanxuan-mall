<script setup lang="ts">
import { computed } from 'vue'
import BaseSheet from '@/components/BaseSheet.vue'
import CheckMark from '@/components/CheckMark.vue'
import type { PriceCoupon } from '@/types/price'
import { yuan } from '@/utils/money'
import { shortTime } from '@/utils/time'

const props = defineProps<{ show: boolean; coupons: PriceCoupon[]; selectedId: number | null }>()
const emit = defineEmits<{ close: []; choose: [id: number | null] }>()

/** 能用的在前面，省得多的排最前 */
const sorted = computed(() => [...props.coupons].sort((a, b) => Number(b.usable) - Number(a.usable) || b.save - a.save))

function pick(c: PriceCoupon) {
  if (c.usable) emit('choose', c.userCouponId)
}
</script>

<template>
  <BaseSheet :show="show" title="用哪张券" @close="emit('close')">
    <view v-if="!coupons.length" class="muted">手里还没有券，去领券中心看看。</view>
    <view v-for="c in sorted" :key="c.userCouponId" class="pc-one" :class="{ off: !c.usable }" role="button" @click="pick(c)">
      <view class="grow">
        <view class="between"><text class="strong">{{ c.text }}</text><text v-if="c.usable" class="money">省 ¥{{ yuan(c.save) }}</text></view>
        <view class="muted small">{{ c.name }} · {{ shortTime(c.endAt) }} 到期</view>
        <!-- 用不了一定要说原因，不然用户会以为是系统坏了 -->
        <view v-if="!c.usable && c.reason" class="small">{{ c.reason }}</view>
      </view>
      <CheckMark :on="c.userCouponId === selectedId" :disabled="!c.usable" />
    </view>
    <view v-if="coupons.length" class="pc-one" role="button" @click="emit('choose', null)">
      <text class="grow">这次不用券</text>
      <CheckMark :on="selectedId === null" />
    </view>
  </BaseSheet>
</template>

<style scoped>
.pc-one {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
}

.pc-one.off {
  color: var(--sub);
  cursor: not-allowed;
}
</style>
