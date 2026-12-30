<script setup lang="ts">
import { yuan } from '@/utils/money'
import ProductArt from './ProductArt.vue'

/** 一行商品：左边小图，中间名字和规格，右边价格和件数。订单、退款、结算都用 */
defineProps<{
  item: { productId: number; title: string; specText: string; art: string; color: string; price: number; quantity: number }
  /** 名字下面多写一句，比如“已退 1 件” */
  note?: string
}>()
</script>

<template>
  <view class="goods-line">
    <view class="goods-line-pic"><ProductArt :art="item.art" :color="item.color" :id="item.productId" /></view>
    <view class="grow">
      <view class="goods-line-title two-lines">{{ item.title }}</view>
      <view v-if="item.specText" class="muted small one-line">{{ item.specText }}</view>
      <view v-if="note" class="small goods-line-note">{{ note }}</view>
      <slot />
    </view>
    <view class="goods-line-side">
      <text class="strong">¥{{ yuan(item.price) }}</text>
      <text class="muted small">×{{ item.quantity }}</text>
    </view>
  </view>
</template>

<style scoped>
.goods-line {
  display: flex;
  gap: 10px;
}

.goods-line-pic {
  flex: none;
  width: 72px;
}

.goods-line-title {
  font-size: 14px;
  line-height: 1.4;
}

.goods-line-note {
  color: var(--price);
}

.goods-line-side {
  display: flex;
  flex: none;
  flex-direction: column;
  align-items: flex-end;
}
</style>
