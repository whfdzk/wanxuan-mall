<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchCoupons, setCouponStatus } from '@/api/marketing'
import type { Coupon } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import StatusTag from '@/components/StatusTag.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import { shortTime } from '@/utils/date'
import { campaignStatus } from '@/utils/dict'
import { count } from '@/utils/format'
import { couponSentence } from '@/utils/rules'
import CouponDialog from './CouponDialog.vue'

const { data, loading, error, load } = useLoader(fetchCoupons)
onMounted(load)

const dialogOpen = ref(false)
const editing = ref<Coupon | null>(null)
function open(item: Coupon | null) {
  editing.value = item
  dialogOpen.value = true
}

const percent = (part: number, whole: number) => (whole > 0 ? Math.min(100, (part / whole) * 100) : 0)

const { run } = useAction()
async function toggle(item: Coupon) {
  const off = item.status === 'ON'
  if (off && !(await confirmDanger('停用优惠券', `“${item.name}”停用后就不能再领了。`, '停用'))) return
  const ok = await run(async () => {
    await setCouponStatus(item.id, off ? 'OFF' : 'ON')
    return off ? '已停用' : '已启用'
  })
  if (ok) void load()
}
</script>

<template>
  <section class="sheet">
    <div class="filters">
      <span class="muted small">发出去以后，只能改名字、总数、结束时间和状态，领到手的券不会变样</span>
      <span class="spacer" />
      <el-button type="primary" @click="open(null)">新增优惠券</el-button>
    </div>
    <el-table v-loading="loading" :data="data ?? []">
      <el-table-column label="优惠券" min-width="230">
        <template #default="{ row }: { row: Coupon }">
          <p class="strong">{{ row.name }}</p>
          <p class="danger">{{ couponSentence(row) }}</p>
        </template>
      </el-table-column>
      <el-table-column label="对谁有效" min-width="140" show-overflow-tooltip prop="scopeText" />
      <el-table-column label="领了多少" min-width="230">
        <template #default="{ row }: { row: Coupon }">
          <div class="bar" :title="`发 ${row.total} 张，领了 ${row.claimed} 张，用了 ${row.used} 张`">
            <i class="claimed" :style="{ width: `${percent(row.claimed, row.total)}%` }" />
            <i class="used" :style="{ width: `${percent(row.used, row.total)}%` }" />
          </div>
          <p class="num small muted">
            领 {{ count(row.claimed) }} / {{ count(row.total) }}，用掉 {{ count(row.used) }}
          </p>
        </template>
      </el-table-column>
      <el-table-column label="每人限领" width="96" align="right">
        <template #default="{ row }: { row: Coupon }"><span class="num">{{ row.perUser }} 张</span></template>
      </el-table-column>
      <el-table-column label="时间" width="200">
        <template #default="{ row }: { row: Coupon }">
          <span class="num">{{ shortTime(row.startAt) }} 到 {{ shortTime(row.endAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }: { row: Coupon }"><StatusTag :status="campaignStatus(row)" /></template>
      </el-table-column>
      <el-table-column label="操作" width="120" align="right">
        <template #default="{ row }: { row: Coupon }">
          <el-button link type="primary" @click="open(row)">编辑</el-button>
          <el-button link :type="row.status === 'ON' ? 'danger' : 'primary'" @click="toggle(row)">
            {{ row.status === 'ON' ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="优惠券没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading" title="还没有优惠券" />
      </template>
    </el-table>
    <CouponDialog v-model="dialogOpen" :editing="editing" @saved="load" />
  </section>
</template>

<style scoped>
/* 灰条是总数，黄的是领走的，黑的是用掉的，三层叠在一起 */
.bar {
  position: relative;
  height: 10px;
  background: var(--gj-mute);
}

.bar i {
  position: absolute;
  inset: 0 auto 0 0;
}

.claimed {
  background: var(--gj-yellow);
}

.used {
  background: var(--gj-ink);
}
</style>
