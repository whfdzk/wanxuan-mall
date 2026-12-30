<script setup lang="ts">
import { watch } from 'vue'
import { fetchStockLogs } from '@/api/stocks'
import type { PageQuery, Stock, StockLog } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import { usePagedList } from '@/composables/usePagedList'
import { fullTime } from '@/utils/date'

const props = defineProps<{ stock: Stock | null }>()
const visible = defineModel<boolean>({ required: true })

const { page, size, total, items, loading, error, load, search } = usePagedList<StockLog, object>(
  (query: PageQuery) => fetchStockLogs(props.stock?.skuId ?? 0, query),
  () => ({}),
)
watch(visible, (open) => {
  if (!open) return
  // 先清掉上一个规格的流水，免得加载时张冠李戴
  items.value = []
  search()
})
</script>

<template>
  <el-drawer v-model="visible" title="库存流水" size="560">
    <GoodsCell
      v-if="stock"
      :art="stock.art"
      :color="stock.color"
      :title="stock.title"
      :sub="`${stock.specText}，现在 ${stock.stock} 件`"
      :seed="stock.productId"
    />
    <el-table v-loading="loading" class="table" :data="items">
      <el-table-column label="时间" width="170">
        <template #default="{ row }: { row: StockLog }"><span class="num">{{ fullTime(row.createdAt) }}</span></template>
      </el-table-column>
      <el-table-column label="变动" width="90" align="right">
        <template #default="{ row }: { row: StockLog }">
          <span class="num strong" :class="{ danger: row.delta < 0 }">{{ row.delta > 0 ? '+' : '' }}{{ row.delta }}</span>
        </template>
      </el-table-column>
      <el-table-column label="原因" prop="reason" width="100" />
      <el-table-column label="单号或备注" min-width="130" show-overflow-tooltip>
        <template #default="{ row }: { row: StockLog }"><span class="num muted">{{ row.refNo || '—' }}</span></template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="流水没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading" title="还没有变动过" />
      </template>
    </el-table>
    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        size="small"
        layout="total, prev, pager, next"
        @current-change="load"
      />
    </div>
  </el-drawer>
</template>

<style scoped>
.table {
  margin-top: 14px;
}
</style>
