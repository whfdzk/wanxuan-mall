<script setup lang="ts">
import { computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { fetchHome } from '@/api/product'
import GoodsFall from '@/components/GoodsFall.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import ProductArt from '@/components/ProductArt.vue'
import { useCartStore } from '@/stores/cart'
import { useCatalogStore } from '@/stores/catalog'
import type { Category } from '@/types/product'
import { go } from '@/utils/nav'
import { useLoad } from '@/utils/useLoad'
import SeckillStrip from './SeckillStrip.vue'

const cart = useCartStore()
const catalog = useCatalogStore()

const { data, firstLoading, blockError, load } = useLoad(async () => {
  const home = await fetchHome()
  // 分类页也要用这份类目，存一下就不用再取
  catalog.categories = home.categories
  return home
})

const categories = computed(() => data.value?.categories.slice(0, 10) ?? [])

function openCategory(c: Category) {
  go('/pages/result/index', { categoryId: c.id, categoryName: c.name })
}

onLoad(load)
onShow(() => cart.showBadge())
</script>

<template>
  <view>
    <!-- 摊位的遮阳棚 -->
    <view class="awning" />
    <view class="home-top">
      <view class="between">
        <view class="brand">
          <text class="brand-name">万选</text>
          <text class="muted small">搜得到，算得清，抢不超</text>
        </view>
        <view class="link" role="button" @click="go('/pages/guide/index')"><LineIcon name="chat" :size="18" />问导购</view>
      </view>
      <view class="search-box" role="button" @click="go('/pages/search/index')">
        <LineIcon name="search" :size="19" />
        <text class="grow muted">搜搜看，比如“红色连衣裙”</text>
        <text class="search-go">搜索</text>
      </view>
    </view>

    <view class="wrap">
      <LoadView :loading="firstLoading" skeleton="grid" :error="blockError" @retry="load">
        <view class="cates">
          <view v-for="c in categories" :key="c.id" class="cate" role="button" @click="openCategory(c)">
            <ProductArt :art="c.art" :id="c.id" :round="8" />
            <text class="tiny one-line">{{ c.name }}</text>
          </view>
        </view>

        <SeckillStrip v-if="data?.seckill" :event="data.seckill" @timeout="load" />

        <view class="doors">
          <view class="door" role="button" @click="go('/pages/coupons/index')">
            <LineIcon name="coupon" :size="24" />
            <view><view class="strong">领券中心</view><view class="muted tiny">先领券，结算时自动挑最省的</view></view>
          </view>
          <view class="door" role="button" @click="go('/pages/guide/index')">
            <LineIcon name="chat" :size="24" />
            <view><view class="strong">AI 导购</view><view class="muted tiny">说说想买什么，帮你找</view></view>
          </view>
        </view>

        <view class="hot-title"><text class="marker">摊位热卖</text></view>
        <GoodsFall v-if="data" :items="data.hot" />
      </LoadView>
    </view>
  </view>
</template>

<style scoped>
/* 一瓣黄一瓣白的棚沿，用一小块图横着铺满 */
.awning {
  height: 22px;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='48' height='22'%3E%3Cpath d='M0 0H24V10A12 11 0 0 1 0 10Z' fill='%23FFCF33'/%3E%3Cpath d='M24 0H48V10A12 11 0 0 1 24 10Z' fill='%23fff'/%3E%3Cpath d='M0 0H48V4H0Z' fill='%231D1D1F'/%3E%3C/svg%3E")
    0 0 / 48px 22px repeat-x;
}

.home-top {
  position: sticky;
  top: 0;
  z-index: 20;
  padding: 10px 12px 8px;
  background: var(--bg);
}

.brand {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.brand-name {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: 1px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 44px;
  margin-top: 8px;
  padding: 0 4px 0 12px;
  background: var(--card);
  border: 2px solid var(--ink);
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
}

.search-go {
  padding: 0 14px;
  background: var(--yellow);
  border-radius: 3px;
  font-weight: 700;
  line-height: 32px;
}

.cates {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px 10px;
  margin-bottom: 14px;
}

.cate {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 0;
  cursor: pointer;
}

.doors {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.door {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 11px 10px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 6px;
  line-height: 1.4;
  cursor: pointer;
}

.hot-title {
  margin: 20px 0 10px;
}
</style>
