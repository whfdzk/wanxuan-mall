<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { echarts, type ChartOption } from '@/utils/echarts'

const props = withDefaults(defineProps<{ option: ChartOption; height?: number }>(), { height: 240 })

const box = ref<HTMLDivElement>()
// 图表实例很大，用 shallowRef，不让 Vue 逐层监听它的内部
const chart = shallowRef<ReturnType<typeof echarts.init>>()
let observer: ResizeObserver | undefined

onMounted(() => {
  if (!box.value) return
  chart.value = echarts.init(box.value)
  chart.value.setOption(props.option)
  observer = new ResizeObserver(() => chart.value?.resize())
  observer.observe(box.value)
})

watch(
  () => props.option,
  // true 表示整个换掉，不和上一次的配置混在一起
  (option) => chart.value?.setOption(option, true),
)

onBeforeUnmount(() => {
  observer?.disconnect()
  chart.value?.dispose()
})
</script>

<template>
  <div ref="box" :style="{ height: `${height}px` }" />
</template>
