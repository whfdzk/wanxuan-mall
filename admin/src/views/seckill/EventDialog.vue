<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createEvent } from '@/api/seckill'
import type { Stock } from '@/api/types'
import GoodsCell from '@/components/GoodsCell.vue'
import SkuPicker from '@/components/SkuPicker.vue'
import TimeRange from '@/components/TimeRange.vue'
import YuanInput from '@/components/YuanInput.vue'
import { useAction } from '@/composables/useAction'
import { toTimeText } from '@/utils/date'
import { money } from '@/utils/format'

const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

interface Draft {
  sku: Stock
  price: number | null
  total: number
}

const name = ref('')
const startAt = ref('')
const endAt = ref('')
const items = ref<Draft[]>([])

/** 默认五分钟后开始、抢一个小时，演示时不用再调 */
const later = (minutes: number) => {
  const date = new Date(Date.now() + minutes * 60_000)
  date.setSeconds(0)
  return toTimeText(date)
}
watch(visible, (open) => {
  if (!open) return
  name.value = ''
  startAt.value = later(5)
  endAt.value = later(65)
  items.value = []
})

const add = (sku: Stock) => {
  // 先按半价填上，件数不超过现有库存
  const price = Math.max(100, Math.round(sku.price / 200) * 100)
  items.value = [...items.value, { sku, price, total: Math.max(1, Math.min(100, sku.stock)) }]
}
const remove = (skuId: number) => (items.value = items.value.filter((item) => item.sku.skuId !== skuId))

const problem = computed(() => {
  if (!name.value) return '还没有起名字'
  if (!startAt.value || !endAt.value) return '还没有选时间'
  if (startAt.value >= endAt.value) return '结束时间要晚于开始时间'
  if (endAt.value <= toTimeText(new Date())) return '结束时间已经过了'
  if (items.value.length === 0) return '还没有挑商品'
  const noPrice = items.value.find((item) => !item.price)
  if (noPrice) return `“${noPrice.sku.title}”还没有填秒杀价`
  const dear = items.value.find((item) => (item.price ?? 0) >= item.sku.price)
  if (dear) return `“${dear.sku.title}”的秒杀价不比平时便宜`
  const over = items.value.find((item) => item.total > item.sku.stock)
  return over ? `“${over.sku.title}”只有 ${over.sku.stock} 件库存，划不出 ${over.total} 件` : ''
})

const { busy, run } = useAction()
async function submit() {
  if (problem.value) return
  const ok = await run(async () => {
    await createEvent({
      name: name.value,
      startAt: startAt.value,
      endAt: endAt.value,
      items: items.value.map((item) => ({ skuId: item.sku.skuId, price: item.price ?? 0, total: item.total })),
    })
    return '场次建好了，货已经划出来'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" title="新建秒杀场次" width="800" :close-on-click-modal="false">
    <el-form label-width="56px" @submit.prevent="submit">
      <el-form-item label="名字" required>
        <el-input v-model.trim="name" maxlength="30" placeholder="如 晚八点场" />
      </el-form-item>
      <el-form-item label="时间" required>
        <TimeRange v-model:start="startAt" v-model:end="endAt" />
      </el-form-item>
      <el-form-item label="商品" required>
        <SkuPicker :picked="items.map((item) => item.sku.skuId)" @pick="add" />
        <p class="field-hint">保存时就从普通库存里划走，两边各卖各的；没卖完的结束后自动还回去</p>
      </el-form-item>
    </el-form>

    <table v-if="items.length">
      <thead>
        <tr>
          <th>商品</th>
          <th>平时卖</th>
          <th>秒杀价</th>
          <th>拿出几件</th>
          <th />
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.sku.skuId">
          <td class="goods">
            <GoodsCell
              :art="item.sku.art"
              :color="item.sku.color"
              :title="item.sku.title"
              :sub="`${item.sku.specText}，库存 ${item.sku.stock}`"
              :seed="item.sku.productId"
            />
          </td>
          <td class="num">{{ money(item.sku.price) }}</td>
          <td><YuanInput v-model="item.price" placeholder="必填" :label="`${item.sku.title} 的秒杀价`" /></td>
          <td>
            <el-input-number v-model="item.total" :min="1" :max="99999" :precision="0" :value-on-clear="1" aria-label="拿出几件" />
          </td>
          <td><el-button link type="danger" @click="remove(item.sku.skuId)">拿掉</el-button></td>
        </tr>
      </tbody>
    </table>

    <template #footer>
      <span class="danger small problem">{{ problem }}</span>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" :disabled="!!problem" @click="submit">建好这一场</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
table {
  width: 100%;
  font-size: 13px;
  border-spacing: 0;
}

th {
  padding: 6px 8px 6px 0;
  color: var(--gj-sub);
  font-size: 12px;
  font-weight: 500;
  text-align: left;
  border-bottom: 1px solid var(--gj-ink);
}

td {
  padding: 8px 12px 8px 0;
  border-bottom: 1px solid var(--gj-mute);
}

.goods {
  max-width: 270px;
}

.problem {
  margin-right: 14px;
}
</style>
