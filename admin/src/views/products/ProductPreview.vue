<script setup lang="ts">
import { computed } from 'vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import { COLORS } from '@/utils/colors'
import type { MatrixRow, Spec } from './specMatrix'
import type { BaseInfo } from './useProductDraft'

/** 用户在列表里看到的那张商品卡，边填边变 */
const props = defineProps<{ base: BaseInfo; specs: Spec[]; rows: MatrixRow[]; art: string; seed: number }>()

const prices = computed(() =>
  props.rows.filter((row) => row.enabled && row.price !== null).map((row) => row.price as number),
)
const min = computed(() => (prices.value.length > 0 ? Math.min(...prices.value) : null))
const several = computed(() => min.value !== null && Math.max(...prices.value) > min.value)
const colors = computed(() => props.specs.find((spec) => spec.name === '颜色')?.values ?? [])
</script>

<template>
  <div class="product-preview">
    <p class="muted small">用户看到的样子</p>
    <div class="card">
      <ProductArt :art="art" :color="colors[0] ?? ''" :seed="seed" :size="238" />
      <div class="words">
        <p class="title">{{ base.title || '还没有写商品名' }}</p>
        <p class="muted small">{{ base.subtitle || '一句话卖点' }}</p>
        <PriceTag v-if="min !== null" :fen="min" :suffix="several ? '起' : ''" />
        <span v-else class="muted small">还没有填价格</span>
      </div>
    </div>
    <div v-if="colors.length > 1" class="colors">
      <span v-for="color in colors" :key="color" class="color">
        <ProductArt :art="art" :color="color" :seed="seed" :size="44" />
        <small :class="{ danger: !COLORS[color] }">{{ color }}</small>
      </span>
    </div>
    <p v-if="colors.some((color) => !COLORS[color])" class="danger small">
      红字的颜色没有对应的色值，商品图会用一个默认颜色
    </p>
  </div>
</template>

<style scoped>
.product-preview {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.card {
  width: 240px;
  background: #ffffff;
  border: 1px solid var(--gj-line);
}

.words {
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: flex-start;
  padding: 12px 12px 14px;
}

.title {
  display: -webkit-box;
  overflow: hidden;
  font-weight: 600;
  line-height: 1.4;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.colors {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  width: 240px;
}

.color {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: var(--gj-sub);
  font-size: 12px;
}
</style>
