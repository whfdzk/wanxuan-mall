<script setup lang="ts">
import { computed } from 'vue'
import type { PriceLine, PriceResult } from '@/api/types'
import { money } from '@/utils/format'

/**
 * 分摊表：一行一件商品，一列一笔优惠，格子里是这笔优惠分给这件商品多少。
 * 横着加是这件商品一共便宜了多少，竖着加正好等于那一笔优惠。
 */
const props = defineProps<{ result: PriceResult }>()

const rules = computed(() => [
  ...new Set(props.result.lines.flatMap((line) => line.discounts.map((item) => item.rule))),
])
const cut = (line: PriceLine, rule: string) =>
  line.discounts.filter((item) => item.rule === rule).reduce((sum, item) => sum + item.amount, 0)
const columnTotal = (rule: string) => props.result.lines.reduce((sum, line) => sum + cut(line, rule), 0)
/** 实付占原价几成，画成一根条，谁便宜得多一眼看出来 */
const share = (line: PriceLine) => (line.origin > 0 ? (line.pay / line.origin) * 100 : 100)
</script>

<template>
  <section class="sheet">
    <div class="sheet-head">
      <h2>每件分到多少优惠</h2>
      <span class="muted small">退其中一件时，就按这里的实付退</span>
    </div>
    <div class="sheet-body scroll">
      <p v-if="rules.length === 0" class="muted">
        {{ result.discount > 0 ? '现在这一版只算总价，不分到每件。到“版本”里换成第三版就能看到' : '这几件没有优惠' }}
      </p>
      <table v-else class="num">
        <thead>
          <tr>
            <th>商品</th>
            <th>原价</th>
            <th v-for="rule in rules" :key="rule">{{ rule }}</th>
            <th>实付</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="line in result.lines" :key="line.skuId">
            <td>
              <p class="name">{{ line.title }}</p>
              <p class="muted small">{{ line.specText }} × {{ line.quantity }}</p>
            </td>
            <td>{{ money(line.origin) }}</td>
            <td v-for="rule in rules" :key="rule" class="cut">
              {{ cut(line, rule) ? `-${money(cut(line, rule))}` : '—' }}
            </td>
            <td class="strong">
              {{ money(line.pay) }}
              <span class="track"><i :style="{ width: `${share(line)}%` }" /></span>
            </td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <td>合计</td>
            <td>{{ money(result.origin) }}</td>
            <td v-for="rule in rules" :key="rule" class="cut">-{{ money(columnTotal(rule)) }}</td>
            <td class="strong">{{ money(result.pay) }}</td>
          </tr>
        </tfoot>
      </table>
    </div>
  </section>
</template>

<style scoped>
.scroll {
  overflow-x: auto;
}

table {
  width: 100%;
  font-size: 13px;
  border-spacing: 0;
}

th,
td {
  padding: 8px 0 8px 16px;
  text-align: right;
  white-space: nowrap;
}

th:first-child,
td:first-child {
  padding-left: 0;
  text-align: left;
}

th {
  color: var(--gj-sub);
  font-size: 12px;
  font-weight: 500;
  border-bottom: 1px solid var(--gj-ink);
}

tbody td {
  border-bottom: 1px solid var(--gj-mute);
}

tfoot td {
  border-top: 1px dashed #b5b4ac;
}

.name {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cut {
  color: var(--gj-price);
}

.track {
  display: block;
  width: 96px;
  height: 5px;
  margin: 4px 0 0 auto;
  background: var(--gj-yellow);
}

i {
  display: block;
  height: 100%;
  background: var(--gj-ink);
}
</style>
