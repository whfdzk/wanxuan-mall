<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { previewRefund, refundOrder } from '@/api/orders'
import type { AdminOrder, OrderItem, RefundItem, RefundPreview } from '@/api/types'
import GoodsCell from '@/components/GoodsCell.vue'
import ReceiptPaper from '@/components/ReceiptPaper.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import { money } from '@/utils/format'

const props = defineProps<{ order: AdminOrder }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ done: [] }>()

/** 订单里每一行要退几件 */
const quantities = ref<Record<number, number>>({})
const rest = (item: OrderItem) => item.quantity - item.refundedQty

const chosen = computed<RefundItem[]>(() =>
  Object.entries(quantities.value)
    .filter(([, quantity]) => quantity > 0)
    .map(([id, quantity]) => ({ orderItemId: Number(id), quantity })),
)

const { data, loading, error, load } = useLoader<RefundPreview, []>(() => previewRefund(props.order.id, chosen.value))

/** 数量改了、新的金额还没回来：这时候显示的是旧数，不能让人点退款 */
const stale = ref(false)
let timer = 0
watch(chosen, (items) => {
  window.clearTimeout(timer)
  stale.value = true
  if (items.length === 0) return
  timer = window.setTimeout(async () => {
    await load()
    // 等的时候又改了数量，这次的结果就不算数，留给下一次
    if (chosen.value === items) stale.value = false
  }, 250)
})

watch(visible, (open) => {
  if (open) quantities.value = Object.fromEntries(props.order.items.map((item) => [item.id, 0]))
})

function chooseAll() {
  quantities.value = Object.fromEntries(props.order.items.map((item) => [item.id, rest(item)]))
}

const specOf = (id: number) => props.order.items.find((item) => item.id === id)?.specText ?? ''
const ready = computed(() => chosen.value.length > 0 && !stale.value && !loading.value && !error.value && !!data.value)

const { busy, run } = useAction()
async function submit() {
  if (!ready.value || !data.value) return
  const amount = money(data.value.amount)
  if (!(await confirmDanger('确认退款', `退 ${amount} 元给用户，退了不能撤回。`, `退 ${amount} 元`))) return
  const ok = await run(async () => {
    await refundOrder(props.order.id, chosen.value)
    return `已退款 ${amount} 元`
  })
  if (!ok) return
  visible.value = false
  emit('done')
}
</script>

<template>
  <el-dialog v-model="visible" title="退款" width="820" :close-on-click-modal="false">
    <div class="refund">
      <div>
        <p class="tip">
          <span class="muted">选要退几件，右边马上算出该退多少</span>
          <el-button link type="primary" @click="chooseAll">剩下的全退</el-button>
        </p>
        <ul>
          <li v-for="item in order.items" :key="item.id">
            <GoodsCell
              class="goods"
              :art="item.art"
              :color="item.color"
              :title="item.title"
              :sub="`${item.specText}，买了 ${item.quantity} 件${item.refundedQty ? `，退过 ${item.refundedQty} 件` : ''}`"
              :seed="item.productId"
            />
            <span v-if="rest(item) === 0" class="muted small">退完了</span>
            <el-input-number
              v-else
              v-model="quantities[item.id]"
              size="small"
              :min="0"
              :max="rest(item)"
              :precision="0"
              :value-on-clear="0"
              :aria-label="`${item.title} 退几件`"
            />
          </li>
        </ul>
      </div>

      <div class="paper">
        <ReceiptPaper title="退款" :note="order.orderNo">
          <p v-if="!chosen.length" class="wait">还没有选商品</p>
          <p v-else-if="error" class="wait danger">{{ error }}</p>
          <p v-else-if="!data" class="wait">正在算</p>
          <div v-else :class="{ old: stale }">
            <div v-for="line in data.lines" :key="line.orderItemId" class="line">
              <p class="row">
                <span>{{ specOf(line.orderItemId) }} × {{ line.quantity }}</span>
                <strong>{{ money(line.amount) }}</strong>
              </p>
              <p class="why">{{ line.detail }}</p>
            </div>
            <p class="row total"><span>该退</span><strong>¥{{ money(data.amount) }}</strong></p>
          </div>
        </ReceiptPaper>
      </div>
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="danger" :loading="busy" :disabled="!ready" @click="submit">退款</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.refund {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 28px;
  align-items: start;
}

.tip {
  display: flex;
  justify-content: space-between;
}

ul {
  margin: 8px 0 0;
  padding: 0;
  list-style: none;
}

li {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--gj-mute);
}

.goods {
  flex: 1;
}

.paper {
  padding: 16px 14px;
  background: var(--gj-bg);
}

.wait {
  padding: 20px 0;
  text-align: center;
}

.old {
  opacity: 0.45;
}

.line + .line {
  margin-top: 10px;
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
}

.why {
  color: var(--gj-sub);
  font-size: 12px;
  line-height: 1.5;
}

.total {
  align-items: baseline;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #b5b4ac;
}

.total strong {
  color: var(--gj-price);
  font-family: var(--gj-font-price);
  font-size: 24px;
}
</style>
