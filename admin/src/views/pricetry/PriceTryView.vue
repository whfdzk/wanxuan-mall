<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { fetchCoupons, tryPrice } from '@/api/marketing'
import type { Coupon, PriceResult, Stock } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ReceiptBill from '@/components/ReceiptBill.vue'
import SkuPicker from '@/components/SkuPicker.vue'
import { useLoader } from '@/composables/useLoader'
import { campaignStatus } from '@/utils/dict'
import { couponSentence } from '@/utils/rules'
import PickedGoods, { type Picked } from './PickedGoods.vue'
import SplitTable from './SplitTable.vue'

const picked = ref<Picked[]>([])
const couponId = ref<number | null>(null)

const coupons = ref<Coupon[]>([])
const couponError = ref('')
onMounted(async () => {
  try {
    // 停用的、过期的配了也没意义，只留能用的和快开始的
    coupons.value = (await fetchCoupons()).filter((item) => campaignStatus(item).tone !== 'mute')
  } catch (e) {
    couponError.value = (e as Error).message
  }
})

const { data, loading, error, load } = useLoader<PriceResult, []>(() =>
  tryPrice({
    items: picked.value.map((item) => ({ skuId: item.sku.skuId, quantity: item.quantity })),
    couponId: couponId.value,
  }),
)

const add = (sku: Stock) => (picked.value = [...picked.value, { sku, quantity: 1 }])

/** 改了商品、数量或券就重新算。等 300 毫秒，连着点加号时只算最后一次 */
let timer = 0
watch(
  [picked, couponId],
  () => {
    window.clearTimeout(timer)
    if (picked.value.length > 0) timer = window.setTimeout(load, 300)
  },
  { deep: true },
)

const lines = computed(() => (data.value?.lines ?? []).map((line) => ({ ...line, key: line.skuId })))
</script>

<template>
  <div class="try-page">
    <div class="left">
      <section class="sheet">
        <div class="sheet-head">
          <h2>买什么</h2>
          <span class="muted small">按现在正在进行的活动来算</span>
        </div>
        <div class="sheet-body">
          <SkuPicker :picked="picked.map((item) => item.sku.skuId)" @pick="add" />
          <PickedGoods v-model="picked" />
          <div class="coupon">
            <span>用哪张券</span>
            <el-select v-model="couponId" clearable placeholder="不用券" :no-data-text="couponError || '没有能用的券'">
              <el-option v-for="item in coupons" :key="item.id" :value="item.id" :label="`${item.name}，${couponSentence(item)}`" />
            </el-select>
          </div>
        </div>
      </section>
      <SplitTable v-if="picked.length && data && !error" :result="data" />
    </div>

    <div v-loading="loading && !data" class="right">
      <EmptyHint v-if="!picked.length" title="小票会打在这里" detail="左边挑几件商品，价格马上算出来" />
      <EmptyHint v-else-if="error" error title="没有算出来" :detail="error" @retry="load" />
      <ReceiptBill
        v-else-if="data"
        title="万选"
        :note="`试算小票，第 ${data.version} 版算法`"
        :lines="lines"
        :steps="data.steps"
        :origin="data.origin"
        :discount="data.discount"
        :pay="data.pay"
      />
    </div>
  </div>
</template>

<style scoped>
.try-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  gap: 28px;
  align-items: start;
}

.left {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.right {
  position: sticky;
  top: 0;
  min-height: 240px;
}

.coupon {
  display: flex;
  align-items: center;
  gap: 14px;
}

.coupon span {
  flex: none;
}
</style>
