<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { fetchProduct } from '@/api/product'
import AppButton from '@/components/AppButton.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import NavHead from '@/components/NavHead.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { packItems } from '@/utils/buyItems'
import { salesText } from '@/utils/money'
import { go, goLogin } from '@/utils/nav'
import { findSku, initialPick, pickValue, priceRange } from '@/utils/sku'
import { toast } from '@/utils/ui'
import { useLoad } from '@/utils/useLoad'
import { useSubmit } from '@/utils/useSubmit'
import ColorRow from './ColorRow.vue'
import CouponSheet from './CouponSheet.vue'
import DealCard from './DealCard.vue'
import ReviewPart from './ReviewPart.vue'
import SkuSheet from './SkuSheet.vue'

const cart = useCartStore()
const user = useUserStore()

let productId = 0
let skuId: number | null = null

const { data: product, firstLoading, blockError, load } = useLoad(() => fetchProduct(productId, skuId))

/** 每一行规格选了什么 */
const picked = ref<string[]>([])
const quantity = ref(1)
const sheet = ref<'' | 'cart' | 'buy' | 'coupon'>('')

const sku = computed(() => (product.value ? findSku(product.value.skus, product.value.specs, picked.value) : null))
const soldOut = computed(() => !!product.value && product.value.skus.every((s) => s.stock <= 0))
const range = computed(() => priceRange(product.value?.skus ?? []))
const price = computed(() => sku.value?.finalPrice ?? range.value.min)
/** 价格最低的那个规格，用来写原价；选好了规格就用选好的 */
const origin = computed(() => (sku.value ?? product.value?.skus.find((s) => s.finalPrice === range.value.min))?.price ?? null)

const colorRow = computed(() => product.value?.specs.findIndex((s) => s.name === '颜色') ?? -1)
/** 大图画哪个颜色：选了颜色就画它，没选就画第一个规格的 */
const color = computed(() => picked.value[colorRow.value] || product.value?.skus[0]?.color || '')

const pickedText = computed(() => {
  if (sku.value) return `${sku.value.specText || '默认规格'}，${quantity.value} 件`
  const missing = product.value?.specs.filter((_, i) => !picked.value[i]).map((s) => s.name) ?? []
  return missing.length ? `还没选${missing.join('、')}` : '选规格'
})

function choose(row: number, value: string) {
  if (!product.value) return
  picked.value = pickValue(product.value.skus, picked.value, row, value)
  // 换了规格库存可能变少，数量不能比库存多
  if (sku.value) quantity.value = Math.max(1, Math.min(quantity.value, sku.value.stock))
}

const { busy, submit: confirm } = useSubmit(async () => {
  if (!sku.value) return
  if (!user.isLogin) {
    goLogin()
    return
  }
  const line = { skuId: sku.value.id, quantity: quantity.value }
  if (sheet.value === 'buy') {
    go('/pages/checkout/index', { items: packItems([line]) })
  } else {
    await cart.add(line.skuId, line.quantity)
    toast('已放进购物车')
  }
  sheet.value = ''
})

async function start() {
  if ((await load()) && product.value) picked.value = initialPick(product.value, skuId)
}

let opened = false
onLoad((query) => {
  productId = Number(query?.id)
  skuId = Number(query?.skuId) || null
  start()
})
onShow(() => {
  // 从结算页回来时库存可能变了，悄悄刷新一下，已经选好的不动
  if (opened) load()
  opened = true
})
</script>

<template>
  <view>
    <NavHead title="商品详情">
      <template #right>
        <view class="cart-door" role="button" aria-label="去购物车" @click="go('/pages/cart/index')">
          <LineIcon name="basket" :size="23" /><text v-if="cart.count" class="cart-num">{{ cart.count }}</text>
        </view>
      </template>
    </NavHead>

    <view v-if="!product" class="wrap"><LoadView :loading="firstLoading" skeleton="page" :error="blockError" @retry="start" /></view>
    <template v-else>
      <view class="hero">
        <ProductArt :art="product.art" :color="color" :id="product.id" :round="0" />
        <view v-if="soldOut" class="hero-out">卖完了</view>
      </view>
      <ColorRow v-if="colorRow >= 0" :product="product" :row="colorRow" :value="picked[colorRow]" @choose="choose" />

      <view class="wrap with-bar">
        <view class="card">
          <PriceTag :price="price" :origin="origin" :off="product.promotions.find((p) => p.text.endsWith('折'))?.text" size="l" :from="!sku && range.max > range.min" />
          <view class="title">{{ product.title }}</view>
          <view v-if="product.subtitle" class="muted small">{{ product.subtitle }}</view>
          <view class="facts muted small">
            <text>卖出 {{ salesText(product.sales) }}</text><text>{{ product.score.toFixed(1) }} 分</text><text>{{ product.brand }}</text>
          </view>
        </view>

        <DealCard :product="product" :picked-text="pickedText" @coupon="sheet = 'coupon'" @spec="sheet = 'cart'" />
        <ReviewPart :product-id="product.id" :score="product.score" :count="product.reviewCount" />

        <view v-if="product.attrs.length" class="card">
          <view class="part-title"><text class="marker">商品信息</text></view>
          <view v-for="a in product.attrs" :key="a.name" class="attr small"><text class="attr-name muted">{{ a.name }}</text><text class="grow">{{ a.value }}</text></view>
        </view>
      </view>

      <view class="bottom-bar">
        <AppButton v-if="soldOut" class="grow" disabled>卖完了，看看别的吧</AppButton>
        <template v-else>
          <AppButton class="grow" kind="dark" @press="sheet = 'cart'">加购物车</AppButton>
          <AppButton class="grow" @press="sheet = 'buy'">马上买</AppButton>
        </template>
      </view>

      <SkuSheet
        :show="sheet === 'cart' || sheet === 'buy'"
        :product="product"
        :picked="picked"
        :sku="sku"
        :quantity="quantity"
        :busy="busy"
        :confirm-text="sheet === 'buy' ? '去结算' : '放进购物车'"
        @choose="choose"
        @quantity="quantity = $event"
        @confirm="confirm"
        @close="sheet = ''"
      />
      <CouponSheet :show="sheet === 'coupon'" :coupons="product.coupons" @close="sheet = ''" @claimed="load" />
    </template>
  </view>
</template>

<style scoped>
.cart-door {
  position: relative;
  padding: 8px 4px;
  cursor: pointer;
}

.cart-num {
  position: absolute;
  top: 1px;
  right: -5px;
  min-width: 17px;
  padding: 0 4px;
  background: var(--yellow);
  border-radius: 9px;
  font-size: 11px;
  font-weight: 700;
  line-height: 17px;
  text-align: center;
}

.hero {
  position: relative;
}

.hero-out {
  position: absolute;
  top: 50%;
  left: 50%;
  padding: 8px 18px;
  background: rgba(29, 29, 31, 0.78);
  border-radius: 4px;
  color: #fff;
  font-weight: 700;
  transform: translate(-50%, -50%) rotate(-6deg);
}

.title {
  margin: 12px 0 2px;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.4;
}

.facts {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  margin-top: 8px;
}

.part-title {
  margin-bottom: 8px;
}

.attr {
  display: flex;
  padding: 7px 0;
  border-top: 1px solid var(--line);
}

.attr-name {
  width: 84px;
}
</style>
