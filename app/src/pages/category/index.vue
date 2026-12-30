<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import ProductArt from '@/components/ProductArt.vue'
import { useCartStore } from '@/stores/cart'
import { useCatalogStore } from '@/stores/catalog'
import type { Category } from '@/types/product'
import { go } from '@/utils/nav'
import { useLoad } from '@/utils/useLoad'

const cart = useCartStore()
const catalog = useCatalogStore()
const { data, firstLoading, blockError, load } = useLoad(catalog.ensure)

const activeId = ref<number | null>(null)
const active = computed(() => data.value?.find((c) => c.id === activeId.value) ?? data.value?.[0])

function open(c: Category) {
  go('/pages/result/index', { categoryId: c.id, categoryName: c.name })
}

onLoad(load)
onShow(() => cart.showBadge())
</script>

<template>
  <view class="cate-page">
    <view class="cate-search" role="button" @click="go('/pages/search/index')">
      <LineIcon name="search" :size="18" /><text class="muted">搜商品</text>
    </view>
    <view v-if="firstLoading || blockError" class="wrap">
      <LoadView :loading="firstLoading" :error="blockError" @retry="load" />
    </view>
    <view v-else class="cate-body">
      <view class="rail">
        <view v-for="c in data" :key="c.id" class="rail-one" :class="{ on: c.id === active?.id }" role="tab" @click="activeId = c.id">
          {{ c.name }}
        </view>
      </view>
      <view v-if="active" class="cate-main">
        <view class="between main-head">
          <text class="marker">{{ active.name }}</text>
          <view class="link" role="button" @click="open(active)">全部<LineIcon name="next" :size="13" /></view>
        </view>
        <view class="kids">
          <view v-for="k in active.children" :key="k.id" class="kid" role="button" @click="open(k)">
            <ProductArt :art="k.art" :id="k.id" :round="6" />
            <text class="small one-line">{{ k.name }}</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.cate-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - var(--window-bottom));
}

.cate-search {
  display: flex;
  flex: none;
  align-items: center;
  gap: 8px;
  height: 40px;
  margin: 10px 12px;
  padding: 0 12px;
  background: var(--card);
  border: 1.5px solid var(--ink);
  border-radius: 5px;
  font-size: 14px;
  cursor: pointer;
}

.cate-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

/* 左右两边各滚各的 */
.rail {
  overflow-y: auto;
  flex: none;
  width: 96px;
  background: var(--fill);
}

.rail-one {
  padding: 15px 6px;
  border-left: 5px solid transparent;
  color: var(--sub);
  font-size: 14px;
  text-align: center;
  cursor: pointer;
}

.rail-one.on {
  background: var(--card);
  border-left-color: var(--yellow);
  color: var(--ink);
  font-weight: 700;
}

.cate-main {
  overflow-y: auto;
  flex: 1;
  min-width: 0;
  padding: 14px 12px;
  background: var(--card);
}

.main-head {
  margin-bottom: 14px;
}

.kids {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px 10px;
}

.kid {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  min-width: 0;
  cursor: pointer;
}
</style>
