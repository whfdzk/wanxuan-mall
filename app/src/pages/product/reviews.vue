<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { fetchReviews } from '@/api/product'
import ListEnd from '@/components/ListEnd.vue'
import LoadView from '@/components/LoadView.vue'
import NavHead from '@/components/NavHead.vue'
import TabStrip from '@/components/TabStrip.vue'
import type { Review, ReviewLevel, ReviewPage } from '@/types/product'
import { usePaged } from '@/utils/usePaged'
import ReviewCard from './ReviewCard.vue'

let productId = 0
const level = ref<ReviewLevel>('all')
const list = usePaged<Review, ReviewPage>((page) => fetchReviews(productId, level.value, page))
const { items, extra, loading, error, noMore, firstLoading, blockError, empty } = list

const tabs = computed(() => [
  { key: 'all' as const, name: '全部' },
  { key: 'good' as const, name: '好评', count: extra.value?.good },
  { key: 'bad' as const, name: '差评', count: extra.value?.bad },
])

function choose(key: ReviewLevel) {
  level.value = key
  list.reload()
}

onLoad((query) => {
  productId = Number(query?.id)
  list.reload()
})
onReachBottom(list.more)
</script>

<template>
  <view>
    <NavHead title="评价"><template #right><text v-if="extra" class="muted small">平均 {{ extra.avg.toFixed(1) }} 分</text></template></NavHead>
    <TabStrip :tabs="tabs" :active="level" @choose="choose" />
    <view class="wrap">
      <LoadView :loading="firstLoading" :error="blockError" :empty="empty" empty-text="没有这一类评价" @retry="list.reload()">
        <view class="card"><ReviewCard v-for="r in items" :key="r.id" :review="r" /></view>
        <ListEnd :loading="loading" :error="error" :no-more="noMore" @retry="list.retry()" />
      </LoadView>
    </view>
  </view>
</template>
