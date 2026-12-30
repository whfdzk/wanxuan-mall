<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { search } from '@/api/product'
import GoodsFall from '@/components/GoodsFall.vue'
import LineIcon from '@/components/LineIcon.vue'
import ListEnd from '@/components/ListEnd.vue'
import LoadView from '@/components/LoadView.vue'
import type { ProductCard } from '@/types/product'
import type { SearchFilter, SearchResult, SortKey } from '@/types/search'
import { back, go, queryText } from '@/utils/nav'
import { usePaged } from '@/utils/usePaged'
import EmptyResult from './EmptyResult.vue'
import FilterDrawer from './FilterDrawer.vue'
import SortBar from './SortBar.vue'
import { activeFilters, emptyFilter } from './filterText'

const q = ref('')
const sort = ref<SortKey>('default')
const filter = reactive<SearchFilter>(emptyFilter())
/** 从分类页点进来时带着名字，结果还没回来就能先显示 */
const categoryName = ref('')
const showDrawer = ref(false)

const list = usePaged<ProductCard, SearchResult>((page) => search(q.value, filter, sort.value, page))
const { items, total, extra, loading, refreshing, error, noMore, firstLoading, blockError, empty } = list

const facets = computed(() => extra.value?.facets ?? null)
const chosen = computed(() => activeFilters(filter, facets.value, categoryName.value))
/** 后端顺带找了哪些近义词，写出来让用户知道为什么会出现酒红色 */
const expanded = computed(() => (extra.value?.expanded ?? []).filter((e) => e.to.length))

/** 条件一变就从第一页重新找，并回到最上面 */
function refresh() {
  uni.pageScrollTo({ scrollTop: 0, duration: 0 })
  list.reload()
}

function changeSort(key: SortKey) {
  sort.value = key
  refresh()
}

function changeFilter(change: Partial<SearchFilter>) {
  Object.assign(filter, change)
  refresh()
}

const clearFilter = () => changeFilter(emptyFilter())

onLoad((query) => {
  q.value = queryText(query?.q)
  filter.categoryId = Number(query?.categoryId) || null
  categoryName.value = queryText(query?.categoryName)
  list.reload()
})
onReachBottom(list.more)
</script>

<template>
  <view>
    <view class="found-top">
      <view class="found-bar">
        <view class="found-back" role="button" aria-label="返回" @click="back()"><LineIcon name="back" :size="22" /></view>
        <view class="found-box" role="button" @click="go('/pages/search/index', { q, from: 'result' })">
          <LineIcon name="search" :size="17" />
          <text class="one-line grow">{{ q || categoryName || '搜商品' }}</text>
        </view>
      </view>
      <SortBar :sort="sort" :filter-count="chosen.length" @choose="changeSort" @filter="showDrawer = true" />
      <view v-if="chosen.length" class="picked">
        <view v-for="c in chosen" :key="c.key" class="picked-one" role="button" :aria-label="`去掉${c.name}`" @click="changeFilter(c.remove)">
          {{ c.name }}<LineIcon name="close" :size="12" />
        </view>
        <text class="link" role="button" @click="clearFilter">全部去掉</text>
      </view>
    </view>

    <view class="wrap found-list">
      <view v-for="e in expanded" :key="e.word" class="expand small">
        把 <text class="strong">{{ e.word }}</text> 也当成 <text class="strong">{{ e.to.join('、') }}</text> 来找
      </view>

      <view v-if="extra?.relaxed && !empty" class="expand small">没有完全对得上的，下面这些最接近</view>

      <LoadView :loading="firstLoading" skeleton="grid" :error="blockError" @retry="refresh">
        <EmptyResult v-if="empty" :q="q" :has-filter="chosen.length > 0" @clear="clearFilter" />
        <template v-else>
          <view class="muted tiny count">一共 {{ total }} 件</view>
          <!-- 换条件时旧结果先变淡，不整页闪成骨架 -->
          <GoodsFall :items="items" :class="{ stale: refreshing }" />
          <ListEnd :loading="loading" :error="error" :no-more="noMore" @retry="list.retry()" />
        </template>
      </LoadView>
    </view>

    <FilterDrawer
      :show="showDrawer"
      :facets="facets"
      :filter="filter"
      :total="total"
      :loading="loading"
      @change="changeFilter"
      @clear="clearFilter"
      @close="showDrawer = false"
    />
  </view>
</template>

<style scoped>
.found-top {
  position: sticky;
  top: 0;
  z-index: 20;
  background: var(--bg);
  border-bottom: 1px solid var(--line);
}

.found-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px 2px;
}

.found-back {
  padding: 8px 0;
  cursor: pointer;
}

.found-box {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 8px;
  min-width: 0;
  height: 40px;
  padding: 0 12px;
  background: var(--card);
  border: 1.5px solid var(--ink);
  border-radius: 6px;
  cursor: pointer;
}

.picked {
  display: flex;
  overflow-x: auto;
  align-items: center;
  gap: 7px;
  padding: 2px 12px 9px;
  scrollbar-width: none;
}

.picked > .link {
  flex: none;
}

.picked-one {
  display: flex;
  flex: none;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  background: var(--ink);
  border-radius: 3px;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
}

.found-list {
  padding-top: 10px;
}

.expand {
  margin-bottom: 8px;
  padding: 7px 10px;
  background: var(--yellow-pale);
  border-left: 4px solid var(--yellow);
}

.count {
  margin-bottom: 7px;
}

.stale {
  opacity: 0.5;
}
</style>
