<script setup lang="ts">
import { ref, watch } from 'vue'
import { yuanToFen } from '@/utils/format'

/**
 * 填钱的输入框：人看到、填的是元，交给外面的是分。
 * 没填是 null，和填了 0 不是一回事。
 */
const props = defineProps<{ modelValue: number | null; placeholder?: string; disabled?: boolean; label?: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: number | null] }>()

const text = ref('')

// 外面把值改了（比如批量填价格），输入框里的字要跟着变
watch(
  () => props.modelValue,
  (fen) => {
    if (parse(text.value) !== fen) text.value = fen === null ? '' : String(fen / 100)
  },
  { immediate: true },
)

function parse(value: string): number | null {
  // 只认最多两位小数的正数，其他的当没填
  return /^\d{1,7}(\.\d{0,2})?$/.test(value) ? yuanToFen(Number(value)) : null
}

function onInput(value: string) {
  text.value = value.trim()
  emit('update:modelValue', parse(text.value))
}

/** 离开时把认不出来的内容清掉，免得看着像填了、其实没填上 */
function onBlur() {
  text.value = props.modelValue === null ? '' : String(props.modelValue / 100)
}
</script>

<template>
  <el-input
    class="yuan-input-root"
    :model-value="text"
    :placeholder="placeholder"
    :disabled="disabled"
    :aria-label="label"
    inputmode="decimal"
    @update:model-value="onInput"
    @blur="onBlur"
  >
    <template #prefix>¥</template>
  </el-input>
</template>

<style scoped>
.yuan-input-root {
  width: 128px;
  font-variant-numeric: tabular-nums;
}
</style>
