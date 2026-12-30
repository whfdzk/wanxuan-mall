<script setup lang="ts">
import { computed } from 'vue'
import CheckMark from '@/components/CheckMark.vue'
import LineIcon from '@/components/LineIcon.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import QtyStepper from '@/components/QtyStepper.vue'
import { useCartStore } from '@/stores/cart'
import type { CartItem } from '@/types/cart'
import { go } from '@/utils/nav'
import { confirmBox, toast } from '@/utils/ui'

const props = defineProps<{ item: CartItem }>()
const cart = useCartStore()

/** 加进来以后库存变少了，现在的数量买不了 */
const tooMany = computed(() => props.item.valid && props.item.quantity > props.item.stock)

const openProduct = () => go('/pages/product/index', { id: props.item.productId, skuId: props.item.skuId })

async function remove() {
  if (await confirmBox('不要这件了？', props.item.title, '删掉')) cart.remove([props.item.id])
}
</script>

<template>
  <view class="cart-line" :class="{ dead: !item.valid }">
    <view class="cart-check" role="checkbox" :aria-checked="item.checked" @click="item.valid && cart.setChecked(item, !item.checked)">
      <CheckMark :on="item.valid && item.checked" :disabled="!item.valid" />
    </view>
    <view class="cart-pic" role="button" @click="openProduct"><ProductArt :art="item.art" :color="item.color" :id="item.productId" /></view>
    <view class="cart-info">
      <view class="between cart-top">
        <view class="cart-title two-lines grow" @click="openProduct">{{ item.title }}</view>
        <view class="cart-remove" role="button" aria-label="删除" @click="remove"><LineIcon name="close" :size="15" /></view>
      </view>
      <view v-if="item.specText" class="muted small one-line">{{ item.specText }}</view>
      <view v-if="tooMany" class="small warn">只剩 {{ item.stock }} 件，要减一点</view>
      <view v-if="item.valid" class="between cart-bottom">
        <PriceTag :price="item.finalPrice" :origin="item.price" size="s" />
        <QtyStepper :value="item.quantity" :max="Math.max(1, item.stock)" @update="cart.setQuantity(item, $event)" @limit="toast(`只有 ${item.stock} 件`)" />
      </view>
      <view v-else class="small">下架或者卖完了</view>
    </view>
  </view>
</template>

<style scoped>
.cart-line {
  display: flex;
  gap: 10px;
  padding: 12px 0;
}

.cart-line + .cart-line {
  border-top: 1px solid var(--line);
}

.cart-line.dead {
  color: var(--sub);
}

.cart-line.dead .cart-pic {
  opacity: 0.5;
}

.cart-check {
  display: flex;
  align-items: center;
  cursor: pointer;
}

.cart-pic {
  flex: none;
  width: 88px;
  cursor: pointer;
}

.cart-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.cart-top {
  align-items: flex-start;
}

.cart-title {
  font-size: 14px;
  line-height: 1.4;
}

.cart-remove {
  padding: 2px 0 6px 8px;
  color: var(--faint);
  cursor: pointer;
}

.cart-bottom {
  flex-wrap: wrap;
  gap: 6px;
  margin-top: auto;
}

.warn {
  color: var(--price);
}
</style>
