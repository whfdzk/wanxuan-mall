<script setup lang="ts">
import { computed } from 'vue'

/** 填折扣：人习惯说 8.5 折，后端存 85 */
const rate = defineModel<number | null>({ required: true })
defineProps<{ disabled?: boolean }>()

const fold = computed({
  get: () => (rate.value === null ? undefined : rate.value / 10),
  set: (value: number | undefined | null) => (rate.value = value ? Math.round(value * 10) : null),
})
</script>

<template>
  <span class="rate-input-root">
    <el-input-number
      v-model="fold"
      :min="0.1"
      :max="9.9"
      :step="0.5"
      :precision="1"
      :disabled="disabled"
      aria-label="打几折"
    />
    折
  </span>
</template>

<style scoped>
.rate-input-root {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>
