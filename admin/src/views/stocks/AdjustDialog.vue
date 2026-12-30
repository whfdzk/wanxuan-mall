<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { adjustStock } from '@/api/stocks'
import type { Stock } from '@/api/types'
import GoodsCell from '@/components/GoodsCell.vue'
import { useAction } from '@/composables/useAction'

const props = defineProps<{ stock: Stock | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const direction = ref<1 | -1>(1)
const amount = ref<number | undefined>()
const note = ref('')
watch(visible, (open) => {
  if (!open) return
  direction.value = 1
  amount.value = undefined
  note.value = ''
})

const NOTES = ['到货入库', '盘点多了', '盘点少了', '破损报废']

const delta = computed(() => direction.value * (amount.value ?? 0))
const after = computed(() => (props.stock?.stock ?? 0) + delta.value)
const ready = computed(() => delta.value !== 0 && after.value >= 0 && note.value !== '')

const { busy, run } = useAction()
async function submit() {
  const sku = props.stock
  if (!sku || !ready.value) return
  const ok = await run(async () => {
    // 传“加减多少”，不传“改成多少”：填表这会儿可能又卖出去几件，传结果会把它们盖掉
    await adjustStock(sku.skuId, delta.value, note.value.slice(0, 40))
    return '调整好了'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" title="调整库存" width="460">
    <template v-if="stock">
      <GoodsCell :art="stock.art" :color="stock.color" :title="stock.title" :sub="stock.specText" :seed="stock.productId" />
      <el-form class="form" label-width="64px" @submit.prevent="submit">
        <el-form-item label="数量">
          <el-radio-group v-model="direction">
            <el-radio-button :value="1">增加</el-radio-button>
            <el-radio-button :value="-1">减少</el-radio-button>
          </el-radio-group>
          <el-input-number v-model="amount" class="amount" :min="1" :max="999999" :precision="0" placeholder="几件" />
        </el-form-item>
        <el-form-item label="原因">
          <el-select v-model="note" filterable allow-create default-first-option placeholder="选一个，或者自己写">
            <el-option v-for="text in NOTES" :key="text" :value="text" :label="text" />
          </el-select>
        </el-form-item>
      </el-form>
      <p class="result num" :class="{ danger: after < 0 }">
        现在 {{ stock.stock }} 件，调整后 <strong>{{ after }}</strong> 件
        <span v-if="after < 0">，不能减到负数</span>
      </p>
    </template>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" :disabled="!ready" @click="submit">确定调整</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.form {
  margin-top: 18px;
}

.amount {
  margin-left: 10px;
}

.result {
  padding: 10px 14px;
  background: var(--gj-bg);
}
</style>
