<script setup lang="ts">
import { onMounted } from 'vue'
import { fetchReviewSummary } from '@/api/ai'
import { fetchReviews } from '@/api/product'
import DemoBadge from '@/components/DemoBadge.vue'
import LineIcon from '@/components/LineIcon.vue'
import { go } from '@/utils/nav'
import { useLoad } from '@/utils/useLoad'
import ReviewCard from './ReviewCard.vue'

/** 详情页里的评价：先给 AI 总结，再放最新的三条 */
const props = defineProps<{ productId: number; score: number; count: number }>()

const { data: summary, error: summaryError, load: loadSummary } = useLoad(() => fetchReviewSummary(props.productId))
const { data: page, error, load: loadReviews } = useLoad(() => fetchReviews(props.productId, 'all', 1, 3))

// 总结和列表分开取：模型回得慢，不能让评价也跟着等
onMounted(() => {
  if (!props.count) return
  loadSummary()
  loadReviews()
})
</script>

<template>
  <view class="card">
    <view class="between review-head">
      <view class="row"><text class="marker">评价</text><text class="muted small review-count">{{ count }} 条 · {{ score.toFixed(1) }} 分</text></view>
      <view v-if="count" class="link" role="button" @click="go('/pages/product/reviews', { id: productId })">看全部<LineIcon name="next" :size="13" /></view>
    </view>
    <view v-if="!count" class="muted small">还没人评价过。</view>
    <template v-else>
      <view class="digest">
        <view class="row digest-head"><LineIcon name="chat" :size="17" /><text class="strong">AI 帮你读完了评价</text><DemoBadge :mode="summary?.mode" /></view>
        <view v-if="summary">
          <view class="small">{{ summary.summary }}</view>
          <view v-if="summary.good.length" class="points">
            <view v-for="p in summary.good" :key="p.point" class="point good"><text class="strong">{{ p.point }}</text><text class="muted">{{ p.count }} 人提到</text><view class="muted quote">“{{ p.quote }}”</view></view>
          </view>
          <view v-if="summary.bad.length" class="points">
            <view v-for="p in summary.bad" :key="p.point" class="point bad"><text class="strong">{{ p.point }}</text><text class="muted">{{ p.count }} 人提到</text><view class="muted quote">“{{ p.quote }}”</view></view>
          </view>
        </view>
        <text v-else-if="summaryError" class="link" role="button" @click="loadSummary">这次没总结出来，点这里再试</text>
        <template v-else><view class="bone digest-bone" /><view class="bone digest-bone short" /></template>
      </view>
      <ReviewCard v-for="r in page?.items" :key="r.id" :review="r" />
      <text v-if="error" class="link" role="button" @click="loadReviews">{{ error }}，点这里重试</text>
    </template>
  </view>
</template>

<style scoped>
.review-head {
  margin-bottom: 10px;
}

.review-count {
  margin-left: 8px;
}

.digest {
  padding: 11px 12px;
  background: var(--fill);
  border-radius: 5px;
}

.digest-head {
  gap: 6px;
  margin-bottom: 6px;
  font-size: 14px;
}

.digest-bone {
  height: 13px;
  margin-top: 8px;
}

.digest-bone.short {
  width: 60%;
}

.points {
  margin-top: 8px;
}

.point {
  padding-left: 9px;
  margin-top: 6px;
  border-left: 3px solid var(--green);
  font-size: 13px;
}

.point.bad {
  border-left-color: var(--price);
}

.point .strong {
  margin-right: 8px;
}

.quote {
  font-size: 12px;
}
</style>
