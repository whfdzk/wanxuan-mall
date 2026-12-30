<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, ref, watch } from 'vue'
import YuanInput from '@/components/YuanInput.vue'
import type { MatrixRow, Spec } from './specMatrix'

/** 二十个规格一个个填太慢：选个范围，一次填好价格和库存 */
const props = defineProps<{ specs: Spec[]; rows: MatrixRow[] }>()

/** "0:酒红" 表示第一种规格是酒红的那些行，空串是全部 */
const scope = ref('')
const price = ref<number | null>(null)
const stock = ref<number | undefined>()

// 选着“酒红”时把酒红删掉了，范围要退回全部
watch(
  () => props.rows,
  (rows) => {
    if (scope.value && !rows.some(inScope)) scope.value = ''
  },
)

function inScope(row: MatrixRow): boolean {
  if (!scope.value) return true
  const cut = scope.value.indexOf(':')
  return row.values[Number(scope.value.slice(0, cut))] === scope.value.slice(cut + 1)
}

const targets = computed(() => props.rows.filter((row) => row.enabled && inScope(row)))

function apply() {
  if (price.value === null && stock.value === undefined) {
    ElMessage.warning('先写上要填的价格或库存')
    return
  }
  for (const row of targets.value) {
    if (price.value !== null) row.price = price.value
    // 已有规格的库存不能改，只填新加的
    if (stock.value !== undefined && row.id === null) row.stock = stock.value
  }
  const old = targets.value.filter((row) => row.id !== null).length
  const skipped = stock.value !== undefined && old > 0 ? `，其中 ${old} 个已有规格没有动库存` : ''
  ElMessage.success(`填好了 ${targets.value.length} 个规格${skipped}`)
}
</script>

<template>
  <div class="batch-fill">
    <strong>批量填</strong>
    <el-select v-model="scope" style="width: 150px" aria-label="填哪些">
      <el-option value="" label="全部规格" />
      <el-option-group v-for="(spec, index) in specs" :key="index" :label="spec.name">
        <el-option v-for="value in spec.values" :key="value" :value="`${index}:${value}`" :label="value" />
      </el-option-group>
    </el-select>
    <YuanInput v-model="price" placeholder="价格" label="批量填的价格" />
    <el-input-number
      v-model="stock"
      :min="0"
      :max="999999"
      :precision="0"
      :controls="false"
      placeholder="库存"
      style="width: 110px"
      aria-label="批量填的库存"
    />
    <el-button @click="apply">填到 {{ targets.length }} 个规格</el-button>
  </div>
</template>

<style scoped>
.batch-fill {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  padding: 10px 14px;
  font-size: 13px;
  background: var(--gj-yellow-soft);
}
</style>
