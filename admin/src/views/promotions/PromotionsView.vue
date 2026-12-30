<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchPromotions, setPromotionStatus } from '@/api/marketing'
import type { Promotion } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import StatusTag from '@/components/StatusTag.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import { shortTime } from '@/utils/date'
import { campaignStatus } from '@/utils/dict'
import { discountSentence, fullCutSentence } from '@/utils/rules'
import PromotionDialog from './PromotionDialog.vue'

const { data, loading, error, load } = useLoader(fetchPromotions)
onMounted(load)

const type = ref<'' | Promotion['type']>('')
const rows = computed(() => (data.value ?? []).filter((item) => !type.value || item.type === type.value))

function sentence(item: Promotion): string {
  // rule 有两种样子，是数组就是满减的几档
  return Array.isArray(item.rule) ? fullCutSentence(item.rule) : discountSentence(item.rule.rate)
}

const dialogOpen = ref(false)
const editing = ref<Promotion | null>(null)
function open(item: Promotion | null) {
  editing.value = item
  dialogOpen.value = true
}

const { run } = useAction()
async function toggle(item: Promotion) {
  const off = item.status === 'ON'
  if (off && !(await confirmDanger('停用活动', `“${item.name}”停用后，新算的价格马上没有这笔优惠，已经下的单不变。`, '停用'))) {
    return
  }
  const ok = await run(async () => {
    await setPromotionStatus(item.id, off ? 'OFF' : 'ON')
    return off ? '已停用' : '已启用'
  })
  if (ok) void load()
}
</script>

<template>
  <section class="sheet">
    <div class="filters">
      <el-radio-group v-model="type">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="DISCOUNT">单品打折</el-radio-button>
        <el-radio-button value="FULL_CUT">满减</el-radio-button>
      </el-radio-group>
      <span class="spacer" />
      <RouterLink to="/price-try" class="try">配好了，去试算一下</RouterLink>
      <el-button type="primary" @click="open(null)">新增活动</el-button>
    </div>

    <el-table v-loading="loading" :data="rows">
      <el-table-column label="活动" min-width="150">
        <template #default="{ row }: { row: Promotion }"><span class="strong">{{ row.name }}</span></template>
      </el-table-column>
      <el-table-column label="规则" min-width="310">
        <template #default="{ row }: { row: Promotion }">
          <span class="kind">{{ row.type === 'DISCOUNT' ? '打折' : '满减' }}</span>{{ sentence(row) }}
        </template>
      </el-table-column>
      <el-table-column label="对谁有效" min-width="140" show-overflow-tooltip prop="scopeText" />
      <el-table-column label="时间" width="200">
        <template #default="{ row }: { row: Promotion }">
          <span class="num">{{ shortTime(row.startAt) }} 到 {{ shortTime(row.endAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }: { row: Promotion }"><StatusTag :status="campaignStatus(row)" /></template>
      </el-table-column>
      <el-table-column label="操作" width="120" align="right">
        <template #default="{ row }: { row: Promotion }">
          <el-button link type="primary" @click="open(row)">编辑</el-button>
          <el-button link :type="row.status === 'ON' ? 'danger' : 'primary'" @click="toggle(row)">
            {{ row.status === 'ON' ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="活动没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading" title="还没有活动" detail="建一个打折或满减，到时间自动生效" />
      </template>
    </el-table>

    <PromotionDialog v-model="dialogOpen" :editing="editing" @saved="load" />
  </section>
</template>

<style scoped>
.kind {
  margin-right: 8px;
  color: var(--gj-price);
}

.try {
  margin-right: 8px;
  color: var(--gj-ink);
  font-size: 13px;
}
</style>
