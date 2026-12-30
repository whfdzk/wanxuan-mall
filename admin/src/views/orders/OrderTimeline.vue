<script setup lang="ts">
import type { OrderLog, OrderStatus } from '@/api/types'
import { fullTime } from '@/utils/date'
import { ORDER_STATUS } from '@/utils/dict'

defineProps<{ logs: OrderLog[] }>()

const nameOf = (status: string) => ORDER_STATUS[status as OrderStatus]?.text ?? status
</script>

<template>
  <section class="sheet">
    <div class="sheet-head"><h2>怎么走过来的</h2></div>
    <ol class="steps">
      <li v-for="(log, index) in logs" :key="index" :class="{ last: index === logs.length - 1 }">
        <span class="dot" />
        <strong>{{ nameOf(log.to) }}</strong>
        <span class="note">{{ log.note }}</span>
        <span class="num muted small">{{ fullTime(log.createdAt) }}</span>
      </li>
    </ol>
  </section>
</template>

<style scoped>
.steps {
  margin: 0;
  padding: 4px 20px 18px;
  list-style: none;
}

li {
  position: relative;
  display: grid;
  grid-template-columns: 86px 1fr auto;
  gap: 12px;
  align-items: baseline;
  padding: 7px 0 7px 22px;
}

/* 圆点之间的竖线，最后一个不画 */
li:not(.last)::after {
  position: absolute;
  top: 24px;
  bottom: -12px;
  left: 5px;
  width: 1px;
  background: #c4c3be;
  content: '';
}

.dot {
  position: absolute;
  top: 13px;
  left: 0;
  width: 11px;
  height: 11px;
  background: #ffffff;
  border: 2px solid var(--gj-ink);
  border-radius: 50%;
}

.last .dot {
  background: var(--gj-yellow);
}

li strong {
  font-weight: 600;
}
</style>
