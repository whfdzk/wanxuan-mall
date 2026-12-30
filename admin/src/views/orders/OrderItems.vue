<script setup lang="ts">
import type { OrderItem } from '@/api/types'
import GoodsCell from '@/components/GoodsCell.vue'
import { money } from '@/utils/format'

defineProps<{ items: OrderItem[] }>()
</script>

<template>
  <section class="sheet">
    <div class="sheet-head">
      <h2>买了什么</h2>
      <span class="muted small">标题、规格、单价都是下单那一刻的，后来改商品不影响</span>
    </div>
    <el-table :data="items">
      <el-table-column label="商品" min-width="230">
        <template #default="{ row }: { row: OrderItem }">
          <GoodsCell :art="row.art" :color="row.color" :title="row.title" :sub="row.specText" :seed="row.productId" />
        </template>
      </el-table-column>
      <el-table-column label="单价 × 数量" width="136" align="right">
        <template #default="{ row }: { row: OrderItem }">
          <span class="num">{{ money(row.price) }} × {{ row.quantity }}</span>
        </template>
      </el-table-column>
      <el-table-column label="分到的优惠" min-width="190">
        <template #default="{ row }: { row: OrderItem }">
          <p v-for="(cut, index) in row.discounts" :key="index" class="cut num">
            <span>{{ cut.rule }}</span><span>-{{ money(cut.amount) }}</span>
          </p>
          <span v-if="!row.discounts.length" class="muted">{{ row.payAmount < row.origin ? '没有分到每件' : '没有' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="实付" width="104" align="right">
        <template #default="{ row }: { row: OrderItem }"><span class="num strong">{{ money(row.payAmount) }}</span></template>
      </el-table-column>
      <el-table-column label="已退" width="116" align="right">
        <template #default="{ row }: { row: OrderItem }">
          <template v-if="row.refundedQty">
            <p class="num">{{ money(row.refunded) }}</p>
            <p class="small muted">{{ row.refundedQty }} 件</p>
          </template>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>
  </section>
</template>

<style scoped>
.cut {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--gj-price);
}
</style>
