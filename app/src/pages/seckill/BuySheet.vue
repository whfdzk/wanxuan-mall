<script setup lang="ts">
import { computed } from 'vue'
import AppButton from '@/components/AppButton.vue'
import BaseSheet from '@/components/BaseSheet.vue'
import ProductArt from '@/components/ProductArt.vue'
import type { SeckillItem } from '@/types/seckill'
import { yuan } from '@/utils/money'
import { go } from '@/utils/nav'
import type { BuyPhase } from './useSeckillBuy'

/** 抢的过程和结果都在这一个面板里 */
const props = defineProps<{ phase: BuyPhase; item: SeckillItem | null; message: string; orderId: number | null }>()
const emit = defineEmits<{ close: [] }>()

const waiting = computed(() => props.phase === 'sending' || props.phase === 'queuing')
const title = computed(() => {
  if (props.phase === 'sending') return '正在抢'
  if (props.phase === 'queuing') return '排队中'
  return props.phase === 'done' ? '抢到了' : '没抢到'
})
const tip = computed(() => {
  if (props.phase === 'sending') return '请求已经发出去了，别重复点'
  if (props.phase === 'queuing') return '货已经给你留了一件，正在排队生成订单，一般几秒就好'
  if (props.phase === 'done') return props.message || '货给你留着，记得在时间内付款'
  return props.message || '手慢了一点，看看别的'
})

function pay() {
  emit('close')
  if (props.orderId) go('/pages/pay/index', { orderId: props.orderId })
}
</script>

<template>
  <BaseSheet :show="phase !== 'idle'" :title="title" @close="emit('close')">
    <view v-if="item" class="grab">
      <view class="grab-pic" :class="{ lost: phase === 'failed' }"><ProductArt :art="item.art" :color="item.color" :id="item.productId" /></view>
      <view class="grow">
        <view class="two-lines">{{ item.title }}</view>
        <view class="money">¥{{ yuan(item.price) }}</view>
        <view class="small muted">{{ tip }}</view>
      </view>
    </view>
    <view v-if="waiting" class="queue"><view v-for="i in 6" :key="i" class="queue-dot" :style="{ animationDelay: `${i * 0.14}s` }" /></view>
    <template #footer>
      <AppButton v-if="phase === 'queuing'" class="grow" kind="plain" @press="emit('close')">先看别的，等会儿再来</AppButton>
      <AppButton v-else-if="phase === 'sending'" class="grow" busy busy-text="正在抢…" />
      <AppButton v-else-if="phase === 'done'" class="grow" @press="pay">去付款</AppButton>
      <AppButton v-else class="grow" kind="dark" @press="emit('close')">知道了</AppButton>
    </template>
  </BaseSheet>
</template>

<style scoped>
.grab {
  display: flex;
  align-items: center;
  gap: 14px;
}

.grab-pic {
  flex: none;
  width: 104px;
}

.grab-pic.lost {
  opacity: 0.5;
}

/* 一排小方块轮流变黄，像队伍在往前挪 */
.queue {
  display: flex;
  justify-content: center;
  gap: 8px;
  padding: 20px 0 6px;
}

.queue-dot {
  width: 26px;
  height: 8px;
  background: var(--fill);
  border-radius: 2px;
  animation: queue-move 0.9s ease-in-out infinite;
}

@keyframes queue-move {
  30% {
    background: var(--yellow);
  }
}
</style>
