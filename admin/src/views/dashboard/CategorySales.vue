<script setup lang="ts">
import { computed } from 'vue'
import type { Dashboard } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import { money } from '@/utils/format'

const props = defineProps<{ items: Dashboard['categories'] }>()

const rows = computed(() => [...props.items].sort((a, b) => b.amount - a.amount).slice(0, 10))
/** 最长的一条占满，其他的跟它比 */
const max = computed(() => Math.max(1, ...rows.value.map((item) => item.amount)))
</script>

<template>
  <section class="sheet">
    <div class="sheet-head">
      <h2>哪类卖得多</h2>
      <span class="muted small">成交额，元</span>
    </div>
    <ul v-if="rows.length" class="bars">
      <li v-for="item in rows" :key="item.name">
        <span class="name">{{ item.name }}</span>
        <span class="track"><i :style="{ width: `${(item.amount / max) * 100}%` }" /></span>
        <span class="num value">{{ money(item.amount) }}</span>
      </li>
    </ul>
    <EmptyHint v-else title="还没有成交" />
  </section>
</template>

<style scoped>
.bars {
  margin: 0;
  padding: 4px 20px 20px;
  list-style: none;
}

li {
  display: grid;
  grid-template-columns: 76px 1fr 104px;
  gap: 12px;
  align-items: center;
  height: 34px;
  font-size: 13px;
}

.name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track {
  height: 12px;
  background: var(--gj-bg);
}

i {
  display: block;
  height: 100%;
  background: var(--gj-ink);
}

li:first-child i {
  background: var(--gj-yellow);
}

.value {
  text-align: right;
}
</style>
