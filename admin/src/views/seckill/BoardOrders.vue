<script setup lang="ts">
import { computed } from 'vue'
import type { SeckillBoard } from '@/api/types'
import { count } from '@/utils/format'

const props = defineProps<{ board: SeckillBoard }>()

const cells = computed(() => [
  { text: '排队中', value: props.board.waiting, note: '抢到了，订单还没写进库' },
  { text: '已下单', value: props.board.orders, note: '每人限一件' },
  { text: '已付款', value: props.board.paid, note: '真正卖掉的' },
  { text: '已关单', value: props.board.closed, note: '没付款，货还回来了' },
])
</script>

<template>
  <section class="sheet board-orders">
    <div v-for="cell in cells" :key="cell.text">
      <p class="muted">{{ cell.text }}</p>
      <strong>{{ count(cell.value) }}</strong>
      <p class="muted small">{{ cell.note }}</p>
    </div>
  </section>
</template>

<style scoped>
.board-orders {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  padding: 18px 0;
}

.board-orders > div {
  padding: 0 20px;
}

.board-orders > div + div {
  border-left: 1px dashed #c4c3be;
}

strong {
  font-family: var(--gj-font-price);
  font-size: 38px;
  font-variant-numeric: tabular-nums;
  font-weight: 600;
  line-height: 1.3;
}
</style>
