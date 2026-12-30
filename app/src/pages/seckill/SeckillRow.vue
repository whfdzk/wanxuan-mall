<script setup lang="ts">
import { computed } from 'vue'
import AppButton from '@/components/AppButton.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import type { SeckillItem, SeckillState } from '@/types/seckill'
import { go } from '@/utils/nav'

const props = defineProps<{ item: SeckillItem; state: SeckillState }>()
const emit = defineEmits<{ press: [] }>()

const sold = computed(() => props.item.total - props.item.left)
const percent = computed(() => (props.item.total ? Math.min(100, Math.round((sold.value / props.item.total) * 100)) : 0))
/** 秒杀价是原价的几折 */
const off = computed(() => {
  const rate = (props.item.price / props.item.originPrice) * 10
  return rate > 0 && rate < 9.95 ? `${rate.toFixed(1).replace('.0', '')}折` : ''
})

const button = computed<{ text: string; kind: 'main' | 'plain'; disabled: boolean }>(() => {
  const { mine, left } = props.item
  // 自己抢到没有，比这一场什么状态更要紧，先判断
  if (mine === 'BOUGHT') return { text: '看订单', kind: 'plain', disabled: false }
  if (mine === 'QUEUING') return { text: '排队中', kind: 'plain', disabled: false }
  if (props.state === 'COMING') return { text: '没开始', kind: 'main', disabled: true }
  if (props.state === 'ENDED') return { text: '结束了', kind: 'main', disabled: true }
  return left > 0 ? { text: '抢', kind: 'main', disabled: false } : { text: '抢光了', kind: 'main', disabled: true }
})
</script>

<template>
  <view class="card sk-row">
    <view class="sk-pic" role="button" @click="go('/pages/product/index', { id: item.productId, skuId: item.skuId })"><ProductArt :art="item.art" :color="item.color" :id="item.productId" /></view>
    <view class="sk-info">
      <view class="sk-title two-lines">{{ item.title }}</view>
      <view v-if="item.specText" class="muted tiny one-line">{{ item.specText }}</view>
      <PriceTag :price="item.price" :origin="item.originPrice" :off="off" />
      <view class="between sk-bottom">
        <view class="grow">
          <view class="sk-bar"><view class="sk-fill" :style="{ width: `${percent}%` }" /></view>
          <text class="muted tiny">{{ state === 'COMING' ? `一共 ${item.total} 件` : `抢走 ${sold} 件，还剩 ${item.left} 件` }}</text>
        </view>
        <AppButton small :kind="button.kind" :disabled="button.disabled" @press="emit('press')">{{ button.text }}</AppButton>
      </view>
    </view>
  </view>
</template>

<style scoped>
.sk-row {
  display: flex;
  gap: 12px;
  padding: 10px;
}

.sk-pic {
  flex: none;
  width: 112px;
  cursor: pointer;
}

.sk-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.sk-title {
  font-size: 14px;
  line-height: 1.4;
}

.sk-bottom {
  gap: 12px;
  margin-top: auto;
}

.sk-bar {
  overflow: hidden;
  height: 7px;
  background: var(--fill);
  border-radius: 4px;
}

.sk-fill {
  height: 100%;
  background: var(--ink);
  border-radius: 4px;
  transition: width 0.4s;
}
</style>
