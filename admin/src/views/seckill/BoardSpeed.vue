<script setup lang="ts">
import { computed } from 'vue'
import type { SeckillBoard } from '@/api/types'
import BaseChart from '@/components/BaseChart.vue'
import { barOption } from '@/utils/echarts'
import { fillSeconds } from './perSecond'

const props = defineProps<{ board: SeckillBoard }>()

const series = computed(() => fillSeconds(props.board.perSecond))
const peak = computed(() => Math.max(0, ...series.value.values))
const option = computed(() =>
  barOption({
    ...series.value,
    format: (value) => `${value} 单`,
    highlight: peak.value > 0 ? series.value.values.indexOf(peak.value) : undefined,
    still: true,
  }),
)
</script>

<template>
  <section class="sheet board-speed">
    <div class="sheet-head">
      <h2>每秒下单</h2>
      <span class="muted small">最近一分钟，最快的一秒 <span class="num">{{ peak }}</span> 单</span>
    </div>
    <div class="body">
      <BaseChart v-if="series.values.length" :option="option" :height="240" />
      <p v-else class="muted none">还没有人下单，开抢以后这里会有柱子</p>
    </div>
  </section>
</template>

<style scoped>
.body {
  padding: 0 20px 16px;
}

.none {
  display: grid;
  place-items: center;
  height: 240px;
}
</style>
