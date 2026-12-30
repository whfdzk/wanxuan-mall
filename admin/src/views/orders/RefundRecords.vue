<script setup lang="ts">
import type { OrderItem, RefundItem, RefundRecord } from '@/api/types'
import { fullTime } from '@/utils/date'
import { money } from '@/utils/format'

const props = defineProps<{ refunds: RefundRecord[]; items: OrderItem[] }>()

function detailOf(record: RefundRecord): RefundItem[] {
  if (typeof record.detail !== 'string') return record.detail
  try {
    return JSON.parse(record.detail) as RefundItem[]
  } catch {
    return []
  }
}

/** [{orderItemId:1,quantity:1}] → “酒红/M × 1” */
function textOf(record: RefundRecord): string {
  const parts = detailOf(record).map((part) => {
    const item = props.items.find((one) => one.id === part.orderItemId)
    return `${item ? `${item.title} ${item.specText}` : '商品'} × ${part.quantity}`
  })
  return parts.join('，') || '—'
}
</script>

<template>
  <section class="sheet">
    <div class="sheet-head"><h2>退款记录</h2></div>
    <el-table :data="refunds">
      <el-table-column label="退款单号" min-width="170">
        <template #default="{ row }: { row: RefundRecord }"><span class="num">{{ row.refundNo }}</span></template>
      </el-table-column>
      <el-table-column label="退了什么" min-width="220">
        <template #default="{ row }: { row: RefundRecord }">{{ textOf(row) }}</template>
      </el-table-column>
      <el-table-column label="金额（元）" width="110" align="right">
        <template #default="{ row }: { row: RefundRecord }"><span class="num strong">{{ money(row.amount) }}</span></template>
      </el-table-column>
      <el-table-column label="谁退的" prop="operator" width="80" />
      <el-table-column label="时间" width="168">
        <template #default="{ row }: { row: RefundRecord }"><span class="num muted">{{ fullTime(row.createdAt) }}</span></template>
      </el-table-column>
    </el-table>
  </section>
</template>
