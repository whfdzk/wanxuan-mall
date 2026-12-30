<script setup lang="ts">
import type { Dashboard } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import { count, money } from '@/utils/format'

defineProps<{ items: Dashboard['top'] }>()
</script>

<template>
  <section class="sheet">
    <div class="sheet-head"><h2>热卖</h2></div>
    <table v-if="items.length">
      <thead>
        <tr>
          <th class="rank">名次</th>
          <th>商品</th>
          <th class="right">卖出（件）</th>
          <th class="right">成交额（元）</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(item, index) in items" :key="item.productId">
          <td class="rank num" :class="{ first: index < 3 }">{{ index + 1 }}</td>
          <td class="goods">
            <RouterLink :to="`/products/${item.productId}`">
              <GoodsCell :art="item.art" :color="item.color" :title="item.title" :seed="item.productId" :size="32" />
            </RouterLink>
          </td>
          <td class="right num">{{ count(item.sold) }}</td>
          <td class="right num">{{ money(item.amount) }}</td>
        </tr>
      </tbody>
    </table>
    <EmptyHint v-else title="还没有卖出商品" />
  </section>
</template>

<style scoped>
table {
  width: 100%;
  padding: 0 20px 16px;
  font-size: 13px;
  border-spacing: 0;
  table-layout: fixed;
}

th {
  padding: 6px 0;
  color: var(--gj-sub);
  font-size: 12px;
  font-weight: 500;
  text-align: left;
  border-bottom: 1px solid var(--gj-ink);
}

td {
  padding: 7px 0;
  border-bottom: 1px solid var(--gj-mute);
}

tr:last-child td {
  border-bottom: 0;
}

.rank {
  width: 48px;
  color: var(--gj-sub);
}

.first {
  color: var(--gj-price);
  font-weight: 700;
}

.right {
  width: 108px;
  text-align: right;
}

.goods a {
  color: inherit;
  text-decoration: none;
}

.goods a:hover {
  text-decoration: underline;
}
</style>
