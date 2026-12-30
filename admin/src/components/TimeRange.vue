<script setup lang="ts">
import { computed } from 'vue'

/** 起止时间。外面是两个字段，选择器要一个数组，在这里转一下 */
const start = defineModel<string>('start', { required: true })
const end = defineModel<string>('end', { required: true })
defineProps<{ lockStart?: boolean }>()

const range = computed({
  get: () => (start.value && end.value ? [start.value, end.value] : null),
  set: (value: string[] | null) => {
    start.value = value?.[0] ?? ''
    end.value = value?.[1] ?? ''
  },
})
</script>

<template>
  <!-- 开始时间不许改时只留结束时间 -->
  <span v-if="lockStart" class="time-range-root">
    <span class="num">{{ start }}</span> 到
    <el-date-picker v-model="end" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" :clearable="false" />
  </span>
  <el-date-picker
    v-else
    v-model="range"
    type="datetimerange"
    value-format="YYYY-MM-DD HH:mm:ss"
    start-placeholder="开始"
    end-placeholder="结束"
    range-separator="到"
  />
</template>

<style scoped>
.time-range-root {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>
