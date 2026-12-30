<script setup lang="ts">
import { computed } from 'vue'
import AppButton from '@/components/AppButton.vue'
import BaseSheet from '@/components/BaseSheet.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import type { ProductDetail, Sku } from '@/types/product'
import { canPick, priceRange } from '@/utils/sku'
import { toast } from '@/utils/ui'

const props = defineProps<{
  show: boolean
  product: ProductDetail
  picked: string[]
  sku: Sku | null
  quantity: number
  busy: boolean
  confirmText: string
}>()
const emit = defineEmits<{
  choose: [row: number, value: string]
  quantity: [value: number]
  confirm: []
  close: []
}>()

const range = computed(() => priceRange(props.product.skus))
const missing = computed(() => props.product.specs.filter((_, i) => !props.picked[i]).map((s) => s.name))

/** 小图的颜色：优先用选好的规格，其次用已经选了的那个颜色 */
const color = computed(() => {
  const near = props.product.skus.find((s) => props.picked.every((v, i) => !v || s.values[i] === v))
  return props.sku?.color ?? near?.color ?? ''
})

const stockText = computed(() => {
  if (!props.sku) return `请选${missing.value.join('、')}`
  if (props.sku.stock <= 0) return '这个规格没货了'
  return props.sku.stock < 10 ? `只剩 ${props.sku.stock} 件` : `还有 ${props.sku.stock} 件`
})

function pick(row: number, value: string) {
  if (canPick(props.product.skus, props.picked, row, value)) emit('choose', row, value)
}

function confirm() {
  // 没选全时按钮照样能点，点了告诉用户缺什么，比一个灰按钮好懂
  if (!props.sku) toast(`还没选${missing.value.join('、')}`)
  else emit('confirm')
}
</script>

<template>
  <BaseSheet :show="show" title="选规格" @close="emit('close')">
    <view class="sku-top">
      <view class="sku-pic"><ProductArt :art="product.art" :color="color" :id="product.id" /></view>
      <view class="sku-info">
        <PriceTag :price="sku?.finalPrice ?? range.min" :origin="sku?.price" :from="!sku && range.max > range.min" />
        <text class="small" :class="sku && sku.stock > 0 && sku.stock < 10 ? 'few' : 'muted'">{{ stockText }}</text>
        <text class="small one-line">{{ picked.filter(Boolean).join(' / ') || product.title }}</text>
      </view>
    </view>

    <view v-for="(spec, row) in product.specs" :key="spec.name" class="sku-spec">
      <view class="sku-name">{{ spec.name }}</view>
      <view class="chips">
        <view
          v-for="v in spec.values"
          :key="v"
          class="chip"
          :class="{ on: picked[row] === v, 'no-stock': !canPick(product.skus, picked, row, v) }"
          role="button"
          :aria-disabled="!canPick(product.skus, picked, row, v)"
          @click="pick(row, v)"
        >{{ v }}</view>
      </view>
    </view>

    <view class="between sku-spec">
      <text class="sku-name inline">数量</text>
      <QtyStepper :value="quantity" :max="Math.max(1, sku?.stock ?? 99)" @update="emit('quantity', $event)" @limit="toast('库存就这么多了')" />
    </view>

    <template #footer>
      <AppButton class="grow" :busy="busy" :disabled="!!sku && sku.stock <= 0" @press="confirm">{{ confirmText }}</AppButton>
    </template>
  </BaseSheet>
</template>

<style scoped>
.sku-top {
  display: flex;
  gap: 12px;
}

.sku-pic {
  flex: none;
  width: 98px;
}

.sku-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  gap: 6px;
  min-width: 0;
}

.few {
  color: var(--price);
}

.sku-spec {
  margin-top: 18px;
}

.sku-name {
  margin-bottom: 9px;
  font-size: 14px;
  font-weight: 600;
}

.sku-name.inline {
  margin-bottom: 0;
}

/* 没货的：变灰，再划一道 */
.chip.no-stock {
  background: linear-gradient(to top right, transparent calc(50% - 0.6px), #cfcec6 50%, transparent calc(50% + 0.6px)), #f7f6f2;
  color: #b9b8b0;
  cursor: not-allowed;
}
</style>
