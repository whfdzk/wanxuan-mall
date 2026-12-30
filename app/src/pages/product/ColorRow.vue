<script setup lang="ts">
import ProductArt from '@/components/ProductArt.vue'
import type { ProductDetail } from '@/types/product'
import { canPick } from '@/utils/sku'

/** 大图下面一排不同颜色的小图，点一下大图跟着变 */
defineProps<{ product: ProductDetail; row: number; value: string }>()
const emit = defineEmits<{ choose: [row: number, value: string] }>()

/** 当前颜色再点一次不用取消：总得有一个颜色拿来画大图 */
function onPick(row: number, next: string, current: string) {
  if (next !== current) emit('choose', row, next)
}
</script>

<template>
  <view class="color-row">
    <view v-for="v in product.specs[row].values" :key="v" class="color-one" role="button" :aria-label="v" @click="onPick(row, v, value)">
      <view class="color-pic" :class="{ on: v === value, none: !canPick(product.skus, [], row, v) }">
        <ProductArt :art="product.art" :color="v" :id="product.id" :round="3" />
      </view>
      <text class="tiny" :class="v === value ? 'strong' : 'muted'">{{ v }}</text>
    </view>
  </view>
</template>

<style scoped>
.color-row {
  display: flex;
  overflow-x: auto;
  gap: 8px;
  padding: 10px 12px 0;
  scrollbar-width: none;
}

.color-one {
  display: flex;
  flex: none;
  flex-direction: column;
  align-items: center;
  width: 58px;
  cursor: pointer;
}

.color-pic {
  width: 100%;
  padding: 2px;
  border: 2px solid transparent;
  border-radius: 6px;
}

.color-pic.on {
  border-color: var(--ink);
}

.color-pic.none {
  opacity: 0.4;
}
</style>
