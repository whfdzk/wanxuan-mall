<script setup lang="ts">
import { moneyShort } from '@/utils/format'

/** 价格写在一张价签上。plain 是素底，用在一屏有很多价格的表格里 */
withDefaults(defineProps<{ fen: number; size?: 'normal' | 'large'; plain?: boolean; suffix?: string }>(), {
  size: 'normal',
  suffix: '',
})
</script>

<template>
  <span class="gj-tag price-tag-root" :class="[size, { plain }]">
    <small>¥</small>{{ moneyShort(fen) }}<em v-if="suffix">{{ suffix }}</em>
  </span>
</template>

<style scoped>
.price-tag-root {
  color: var(--gj-price);
  font-family: var(--gj-font-price);
  font-size: 15px;
  font-variant-numeric: tabular-nums;
  background: var(--gj-yellow);
}

.plain {
  background: var(--gj-mute);
}

.large {
  padding: 0 14px 0 26px;
  font-size: 26px;
  line-height: 40px;
  clip-path: polygon(12px 0, 100% 0, 100% 100%, 0 100%, 0 12px);
}

.large::before {
  left: 10px;
  width: 7px;
  height: 7px;
}

small {
  margin-right: 2px;
  font-size: 0.75em;
}

em {
  margin-left: 3px;
  color: var(--gj-text);
  font-family: var(--gj-font);
  font-size: 0.7em;
  font-style: normal;
}
</style>
