<script setup lang="ts">
import type { Stock } from '@/api/types'
import GoodsCell from '@/components/GoodsCell.vue'
import { money } from '@/utils/format'

export interface Picked {
  sku: Stock
  quantity: number
}

const list = defineModel<Picked[]>({ required: true })
const remove = (skuId: number) => (list.value = list.value.filter((item) => item.sku.skuId !== skuId))
</script>

<template>
  <ul class="picked-goods">
    <li v-for="item in list" :key="item.sku.skuId">
      <GoodsCell
        class="goods"
        :art="item.sku.art"
        :color="item.sku.color"
        :title="item.sku.title"
        :sub="item.sku.specText"
        :seed="item.sku.productId"
      />
      <span class="num price-cell">¥{{ money(item.sku.price) }}</span>
      <el-input-number
        v-model="item.quantity"
        size="small"
        :min="1"
        :max="99"
        :precision="0"
        :value-on-clear="1"
        :aria-label="`${item.sku.title} 的数量`"
      />
      <el-button link type="danger" @click="remove(item.sku.skuId)">拿掉</el-button>
    </li>
  </ul>
</template>

<style scoped>
.picked-goods {
  margin: 8px 0 16px;
  padding: 0;
  list-style: none;
}

li {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px solid var(--gj-mute);
}

.goods {
  flex: 1;
}

.price-cell {
  width: 96px;
  text-align: right;
}
</style>
