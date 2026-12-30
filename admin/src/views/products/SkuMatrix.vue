<script setup lang="ts">
import { computed } from 'vue'
import YuanInput from '@/components/YuanInput.vue'
import { count } from '@/utils/format'
import BatchFill from './BatchFill.vue'
import type { MatrixRow, Spec } from './specMatrix'

/** 第二步：所有组合排成一张表，填价格和库存。行对象是外面传进来的同一份，直接改就行 */
const props = defineProps<{ specs: Spec[]; rows: MatrixRow[] }>()

/** 第一种规格相同的连着好几行，合并成一格。每个值占的行数 = 后面几种规格的组合数 */
const span = computed(() => props.specs.slice(1).reduce((product, spec) => product * spec.values.length, 1))
const selling = computed(() => props.rows.filter((row) => row.enabled).length)

function setStock(row: MatrixRow, text: string) {
  row.stock = /^\d{1,6}$/.test(text.trim()) ? Number(text) : null
}
</script>

<template>
  <div class="sku-matrix">
    <BatchFill v-if="rows.length > 1" :specs="specs" :rows="rows" />
    <p v-if="rows.length === 0" class="wait">给上面每种规格至少加一个值，这里就会排出所有组合</p>
    <div v-else class="scroll">
      <table>
        <thead>
          <tr>
            <th v-for="spec in specs" :key="spec.name">{{ spec.name || '规格' }}</th>
            <th v-if="specs.length === 0">规格</th>
            <th>价格（元）</th>
            <th>库存（件）</th>
            <th class="right">卖出</th>
            <th v-if="rows.length > 1" class="right">在卖</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(row, index) in rows" :key="row.key" :class="{ off: !row.enabled }">
            <template v-for="(value, at) in row.values" :key="at">
              <td v-if="at > 0 || index % span === 0" :rowspan="at === 0 ? span : 1" :class="{ first: at === 0 }">
                {{ value }}
              </td>
            </template>
            <td v-if="specs.length === 0">默认</td>
            <td>
              <YuanInput v-model="row.price" :disabled="!row.enabled" placeholder="必填" :label="`${row.key} 的价格`" />
            </td>
            <td>
              <span v-if="row.id !== null" class="num readonly">{{ count(row.stock ?? 0) }}</span>
              <el-input
                v-else
                class="stock"
                :model-value="row.stock === null ? '' : String(row.stock)"
                :disabled="!row.enabled"
                placeholder="必填"
                inputmode="numeric"
                :aria-label="`${row.key} 的库存`"
                @update:model-value="(text: string) => setStock(row, text)"
              />
            </td>
            <td class="right num muted">{{ row.id === null ? '新' : count(row.sold) }}</td>
            <td v-if="rows.length > 1" class="right">
              <el-switch v-model="row.enabled" size="small" :aria-label="`${row.key} 卖不卖`" />
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p v-if="rows.length" class="muted small foot">
      一共 {{ rows.length }} 种组合，{{ selling }} 种在卖。
      <template v-if="rows.some((row) => row.id !== null)">
        已有规格的库存不能在这里改：你填的时候可能又卖出去几件，直接写数字会把那几件盖掉。要加减去
        <RouterLink to="/stocks">库存</RouterLink> 里调整。
      </template>
    </p>
  </div>
</template>

<style scoped>
.wait {
  padding: 28px;
  color: var(--gj-sub);
  text-align: center;
  border: 1px dashed #c4c3be;
}

.scroll {
  max-height: 560px;
  overflow: auto;
  border: 1px solid var(--gj-line);
}

table {
  width: 100%;
  font-size: 13px;
  border-spacing: 0;
}

th {
  position: sticky;
  top: 0;
  z-index: 1;
  padding: 9px 12px;
  color: var(--gj-sub);
  font-size: 12px;
  font-weight: 500;
  text-align: left;
  background: #ffffff;
  border-bottom: 1px solid var(--gj-ink);
}

td {
  padding: 6px 12px;
  border-bottom: 1px solid var(--gj-mute);
}

td.first {
  font-weight: 600;
  vertical-align: top;
  background: #ffffff;
  border-right: 1px solid var(--gj-mute);
  padding-top: 12px;
}

.off td:not(.first) {
  color: #a5a49c;
  background: var(--gj-bg);
}

.right {
  text-align: right;
}

.stock {
  width: 110px;
}

.readonly {
  display: inline-block;
  width: 110px;
  padding: 0 11px;
  line-height: 30px;
  background: var(--gj-bg);
}

.foot {
  margin-top: 10px;
}

.foot a {
  color: var(--gj-ink);
}
</style>
