<script setup lang="ts">
import ProductArt from './ProductArt.vue'

/** 商品图加标题加规格，表格里到处都用 */
withDefaults(
  defineProps<{ art: string; color: string; title: string; sub?: string; seed?: number; size?: number }>(),
  { sub: '', seed: 0, size: 40 },
)
</script>

<template>
  <span class="goods-cell-root">
    <ProductArt :art="art" :color="color" :seed="seed" :size="size" />
    <span class="words">
      <span class="name" :title="title">{{ title }}</span>
      <span v-if="sub" class="sub">{{ sub }}</span>
    </span>
  </span>
</template>

<style scoped>
.goods-cell-root {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.words {
  min-width: 0;
  line-height: 1.45;
}

.name,
.sub {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sub {
  color: var(--gj-sub);
  font-size: 12px;
}
</style>
