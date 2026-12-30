<script setup lang="ts">
import { computed } from 'vue'
import CountDigits from '@/components/CountDigits.vue'
import LineIcon from '@/components/LineIcon.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import type { SeckillEvent } from '@/types/seckill'
import { go } from '@/utils/nav'
import { useCountdown } from '@/utils/useCountdown'

/** 首页的秒杀条：正在抢就数到结束，没开始就数到开始 */
const props = defineProps<{ event: SeckillEvent }>()
const emit = defineEmits<{ timeout: [] }>()

const running = computed(() => props.event.state === 'RUNNING')
const left = useCountdown(
  () => (running.value ? props.event.endAt : props.event.startAt),
  // 晚半秒再说，避免比服务器早一点点，取回来还是“没开始”
  () => setTimeout(() => emit('timeout'), 500),
)
</script>

<template>
  <view class="kill-strip" role="button" @click="go('/pages/seckill/index', { eventId: event.id })">
    <view class="between">
      <view class="kill-head">
        <LineIcon name="bolt" :size="18" solid />
        <text class="kill-name one-line">{{ event.name }}</text>
      </view>
      <view class="kill-time">
        <text class="tiny">{{ running ? '离结束' : '离开始' }}</text>
        <CountDigits :seconds="left" />
      </view>
    </view>
    <scroll-view scroll-x class="kill-scroll">
      <view class="kill-list">
        <view v-for="item in event.items.slice(0, 8)" :key="item.id" class="kill-item">
          <ProductArt :art="item.art" :color="item.color" :id="item.productId" />
          <PriceTag :price="item.price" size="s" />
          <text class="kill-origin tiny">¥{{ item.originPrice / 100 }}</text>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<style scoped>
.kill-strip {
  margin-bottom: 8px;
  padding: 12px 0 12px 12px;
  background: var(--ink);
  border-radius: 6px;
  color: #fff;
  cursor: pointer;
}

.kill-head {
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  color: var(--yellow);
}

.kill-name {
  font-size: 16px;
  font-weight: 700;
}

.kill-time {
  display: flex;
  flex: none;
  align-items: center;
  gap: 7px;
  padding-right: 12px;
}

.kill-scroll {
  margin-top: 11px;
  white-space: nowrap;
}

.kill-list {
  display: inline-flex;
  gap: 9px;
  padding-right: 12px;
}

.kill-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  width: 92px;
}

.kill-origin {
  color: #a9a8a2;
  text-decoration: line-through;
}
</style>
