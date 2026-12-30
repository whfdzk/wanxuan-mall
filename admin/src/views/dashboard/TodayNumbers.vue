<script setup lang="ts">
import { computed } from 'vue'
import type { Dashboard } from '@/api/types'
import { count, money } from '@/utils/format'

const props = defineProps<{ cards: Dashboard['cards'] }>()

/** 要人处理的事，点一下就到对应的列表，条件也带过去 */
const todos = computed(() => [
  { text: '待发货', value: props.cards.toShip, unit: '单', to: { path: '/orders', query: { status: 'PAID' } } },
  { text: '等着付款', value: props.cards.unpaid, unit: '单', to: { path: '/orders', query: { status: 'UNPAID' } } },
  { text: '快卖完了', value: props.cards.lowStock, unit: '个规格', to: { path: '/stocks', query: { low: '1' } } },
])
</script>

<template>
  <section class="sheet today">
    <div class="sold">
      <p class="muted">今天成交</p>
      <p class="amount"><small>¥</small>{{ money(cards.todayAmount) }}</p>
      <p class="muted">
        <span class="num strong ink">{{ count(cards.todayOrders) }}</span> 单，退款
        <span class="num strong ink">¥{{ money(cards.refundToday) }}</span>
      </p>
    </div>
    <div class="todos">
      <RouterLink
        v-for="item in todos"
        :key="item.text"
        :to="item.to"
        class="gj-tag todo"
        :class="{ zero: item.value === 0 }"
      >
        <span>{{ item.text }}</span>
        <strong>{{ count(item.value) }}</strong>
        <small>{{ item.unit }}</small>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.today {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 40px;
  padding: 22px 24px;
}

.amount {
  font-family: var(--gj-font-price);
  font-size: 46px;
  font-variant-numeric: tabular-nums;
  line-height: 1.25;
}

.amount small {
  margin-right: 4px;
  font-size: 24px;
}

.ink {
  color: var(--gj-ink);
}

.todos {
  display: flex;
  gap: 14px;
}

.todo {
  --hole: #ffffff;

  display: grid;
  grid-template-columns: auto auto;
  gap: 0 6px;
  align-items: baseline;
  justify-content: start;
  min-width: 158px;
  padding: 10px 18px 10px 40px;
  color: var(--gj-ink);
  line-height: 1.4;
  text-decoration: none;
  background: var(--gj-yellow);
  clip-path: polygon(18px 0, 100% 0, 100% 100%, 0 100%, 0 18px);
}

.todo::before {
  left: 15px;
  width: 9px;
  height: 9px;
}

.todo:hover {
  background: var(--gj-yellow-deep);
}

/* 没有要处理的就褪成灰的，不抢眼 */
.todo.zero {
  color: var(--gj-sub);
  background: var(--gj-mute);
}

.todo span {
  grid-column: 1 / -1;
  font-size: 13px;
}

.todo strong {
  font-family: var(--gj-font-price);
  font-size: 28px;
  font-weight: 600;
}
</style>
