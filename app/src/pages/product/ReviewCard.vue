<script setup lang="ts">
import LineIcon from '@/components/LineIcon.vue'
import type { Review } from '@/types/product'
import { dayText } from '@/utils/time'

defineProps<{ review: Review }>()
</script>

<template>
  <view class="review-one">
    <view class="between">
      <text class="strong small">{{ review.nickname }}</text>
      <view class="stars" :aria-label="`${review.score} 星`">
        <LineIcon v-for="i in 5" :key="i" name="star" :size="13" :solid="i <= review.score" :class="{ pale: i > review.score }" />
      </view>
    </view>
    <view class="review-text">{{ review.content }}</view>
    <view class="muted tiny">{{ dayText(review.createdAt) }}<text v-if="review.specText"> · {{ review.specText }}</text></view>
  </view>
</template>

<style scoped>
.review-one {
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
}

.review-one:last-child {
  padding-bottom: 2px;
  border-bottom: none;
}

.stars {
  display: flex;
  gap: 1px;
  color: var(--yellow-deep);
}

.pale {
  color: #d5d4cc;
}

.review-text {
  margin: 4px 0;
  font-size: 14px;
}
</style>
