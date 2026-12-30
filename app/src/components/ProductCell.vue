<script setup lang="ts">
import { computed } from 'vue'
import type { ProductCard } from '@/types/product'
import { salesText } from '@/utils/money'
import { go } from '@/utils/nav'
import PriceTag from './PriceTag.vue'
import ProductArt from './ProductArt.vue'

/** 瀑布流里的一格商品 */
const props = withDefaults(defineProps<{ item: ProductCard; ratio?: number }>(), { ratio: 1 })

// 打折写进价签里，剩下的满减标签放在下面
const off = computed(() => props.item.tags.find((t) => t.endsWith('折')) ?? '')
const otherTags = computed(() => props.item.tags.filter((t) => t !== off.value).slice(0, 2))

function open() {
  go('/pages/product/index', { id: props.item.id, skuId: props.item.skuId })
}
</script>

<template>
  <view class="goods-cell" role="button" @click="open">
    <ProductArt :art="item.art" :color="item.color" :id="item.id" :ratio="ratio" :round="0" />
    <view class="goods-info">
      <view class="goods-title two-lines">{{ item.title }}</view>
      <view v-if="item.specText" class="muted tiny one-line">{{ item.specText }}</view>
      <PriceTag :price="item.price" :origin="item.originPrice" :off="off" />
      <view v-if="otherTags.length" class="goods-tags">
        <text v-for="t in otherTags" :key="t" class="promo">{{ t }}</text>
      </view>
      <view class="muted tiny one-line">卖出 {{ salesText(item.sales) }} · {{ item.score.toFixed(1) }} 分</view>
    </view>
  </view>
</template>

<style scoped>
.goods-cell {
  overflow: hidden;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 6px;
  cursor: pointer;
}

.goods-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 9px 9px 10px;
}

.goods-title {
  font-size: 14px;
  line-height: 1.4;
}

.goods-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
</style>
