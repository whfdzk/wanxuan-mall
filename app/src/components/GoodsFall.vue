<script setup lang="ts">
import { computed } from 'vue'
import type { ProductCard } from '@/types/product'
import ProductCell from './ProductCell.vue'

/** 两列瀑布流 */
const props = defineProps<{ items: ProductCard[] }>()

// 图片高矮错开，两列才有起伏。按编号固定下来，刷新后不会变
const RATIOS = [1, 0.84, 1.14]
const ratioOf = (item: ProductCard) => RATIOS[item.id % RATIOS.length]

/** 估一下这一格有多高（以列宽为 1），只用来决定放哪一列，不用很准 */
function guessHeight(item: ProductCard): number {
  const titleLines = item.title.length > 12 ? 2 : 1
  return 1 / ratioOf(item) + 0.36 + titleLines * 0.11
}

// 谁矮就往谁那边放。每件的位置只取决于它前面的商品，
// 所以往下加载时，已经在屏幕上的不会跳来跳去。
const columns = computed(() => {
  const result: ProductCard[][] = [[], []]
  const heights = [0, 0]
  for (const item of props.items) {
    const side = heights[0] <= heights[1] ? 0 : 1
    result[side].push(item)
    heights[side] += guessHeight(item)
  }
  return result
})
</script>

<template>
  <view class="fall">
    <view v-for="(column, i) in columns" :key="i" class="fall-column">
      <ProductCell v-for="item in column" :key="`${item.id}-${item.skuId}`" :item="item" :ratio="ratioOf(item)" />
    </view>
  </view>
</template>

<style scoped>
.fall {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.fall-column {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}
</style>
