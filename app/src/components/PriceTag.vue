<script setup lang="ts">
import { computed } from 'vue'
import { yuan } from '@/utils/money'

// 价签：左边黄色一截带小孔、切掉一个角，写折扣；右边写价格
const props = withDefaults(
  defineProps<{
    price: number
    origin?: number | null
    /** 折扣，比如“8.5折”，没有就只留小孔 */
    off?: string
    size?: 's' | 'm' | 'l'
    /** 有几种价格时，后面加个“起” */
    from?: boolean
  }>(),
  { origin: null, off: '', size: 'm', from: false },
)

/** 整数大、小数小，一眼先看到元 */
const parts = computed(() => yuan(props.price).split('.'))
</script>

<template>
  <view class="ptag" :class="size">
    <view class="ptag-card">
      <view class="ptag-head">
        <view class="ptag-hole" />
        <text v-if="off" class="ptag-off">{{ off }}</text>
      </view>
      <view class="ptag-body">
        <text class="ptag-small">¥</text>
        <text class="ptag-big">{{ parts[0] }}</text>
        <text v-if="parts[1]" class="ptag-small">.{{ parts[1] }}</text>
        <text v-if="from" class="ptag-from">起</text>
      </view>
    </view>
    <text v-if="origin && origin > price" class="ptag-origin">¥{{ yuan(origin) }}</text>
  </view>
</template>

<style scoped>
.ptag {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px 6px;
  min-width: 0;
}

.ptag-card {
  display: flex;
  flex: none;
  height: 26px;
  background: var(--yellow-pale);
  border-radius: 2px;
  /* 左上角切掉一块 */
  clip-path: polygon(8px 0, 100% 0, 100% 100%, 0 100%, 0 8px);
}

.ptag-head {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 5px 0 6px;
  background: var(--yellow);
}

.ptag-hole {
  width: 6px;
  height: 6px;
  background: var(--card);
  border: 1.5px solid var(--ink);
  border-radius: 50%;
}

.ptag-off {
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
}

.ptag-body {
  display: flex;
  align-items: baseline;
  padding: 0 7px 0 6px;
  color: var(--price);
  font-family: var(--price-font);
  font-weight: 700;
  line-height: 26px;
}

.ptag-small {
  font-size: 12px;
}

.ptag-big {
  font-size: 18px;
}

.ptag-from {
  margin-left: 2px;
  font-size: 11px;
  font-weight: 400;
}

.ptag-origin {
  color: var(--faint);
  font-size: 12px;
  text-decoration: line-through;
}

.ptag.s .ptag-card {
  height: 22px;
}

.ptag.s .ptag-body {
  line-height: 22px;
}

.ptag.s .ptag-big {
  font-size: 15px;
}

.ptag.s .ptag-small {
  font-size: 11px;
}

.ptag.l .ptag-card {
  height: 42px;
  clip-path: polygon(13px 0, 100% 0, 100% 100%, 0 100%, 0 13px);
}

.ptag.l .ptag-head {
  gap: 6px;
  padding: 0 9px 0 11px;
}

.ptag.l .ptag-hole {
  width: 9px;
  height: 9px;
  border-width: 2px;
}

.ptag.l .ptag-off {
  font-size: 14px;
}

.ptag.l .ptag-body {
  padding: 0 12px 0 10px;
  line-height: 42px;
}

.ptag.l .ptag-big {
  font-size: 28px;
}

.ptag.l .ptag-small {
  font-size: 16px;
}

.ptag.l .ptag-origin {
  font-size: 14px;
}
</style>
