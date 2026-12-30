<script setup lang="ts">
import { computed } from 'vue'
import { ARTS, shapeOf } from '@/utils/art'
import { artColor, isPale, tint } from '@/utils/colors'

/**
 * 按代号画商品图。根元素的类名起得特别（pa-root），
 * 是因为父页面的 scoped 样式会套到子组件的根元素上，用普通名字容易撞车。
 */
const props = withDefaults(defineProps<{ art: string; color?: string; seed?: number; size?: number }>(), {
  color: '',
  seed: 0,
  size: 40,
})

const shape = computed(() => shapeOf(props.art))
const main = computed(() => artColor(props.color, props.seed))
const back = computed(() => (isPale(main.value) ? '#DAD8CF' : tint(main.value)))
</script>

<template>
  <span class="pa-root" :style="{ width: `${size}px`, height: `${size}px`, background: back }">
    <svg viewBox="0 0 64 64" role="img" :aria-label="`${color}${ARTS[art]?.name ?? '商品'}`">
      <path v-for="d in shape.main" :key="d" :d="d" :fill="main" />
      <path v-for="d in shape.dark" :key="d" :d="d" fill="#000000" fill-opacity="0.22" />
      <path
        v-for="d in shape.line"
        :key="d"
        :d="d"
        fill="none"
        stroke="#000000"
        stroke-opacity="0.38"
        stroke-width="2"
        stroke-linecap="round"
      />
    </svg>
  </span>
</template>

<style scoped>
.pa-root {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
}

svg {
  width: 74%;
  height: 74%;
}
</style>
