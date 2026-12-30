<script setup lang="ts">
import AppButton from './AppButton.vue'

// 一个页面要取数据，总有四种样子：加载中、出错、没内容、有内容。
// 前三种都由它来画，页面只管写“有内容”的部分。
withDefaults(
  defineProps<{
    loading?: boolean
    /** 骨架的样子：grid 两列商品，list 一行一条，page 大图加文字 */
    skeleton?: 'grid' | 'list' | 'page'
    error?: string
    empty?: boolean
    emptyText?: string
    emptyTip?: string
  }>(),
  { loading: false, skeleton: 'list', error: '', empty: false, emptyText: '这里还是空的', emptyTip: '' },
)
defineEmits<{ retry: [] }>()
</script>

<template>
  <view v-if="loading" class="load-bones" :class="skeleton" aria-label="正在加载">
    <template v-if="skeleton === 'grid'">
      <view v-for="i in 6" :key="i" class="load-cell">
        <view class="bone pic" />
        <view class="bone text" />
        <view class="bone text half" />
      </view>
    </template>
    <template v-else-if="skeleton === 'page'">
      <view class="bone hero" />
      <view class="bone text" />
      <view class="bone text half" />
      <view class="bone block" />
      <view class="bone block" />
    </template>
    <template v-else>
      <view v-for="i in 5" :key="i" class="load-row">
        <view class="bone thumb" />
        <view class="grow"><view class="bone text" /><view class="bone text half" /></view>
      </view>
    </template>
  </view>

  <view v-else-if="error || empty" class="load-state">
    <!-- 一张没写字的价签；出错时画成撕破的样子 -->
    <svg width="104" height="72" viewBox="0 0 104 72" fill="none" aria-hidden="true">
      <path d="M22 8H96V64H8V22Z" fill="#fff" stroke="#1D1D1F" stroke-width="2.4" stroke-linejoin="round" />
      <circle cx="24" cy="24" r="4.5" fill="#F6F6F3" stroke="#1D1D1F" stroke-width="2.4" />
      <path d="M22 20Q10 10 14 2" stroke="#A3A29A" stroke-width="2.2" stroke-linecap="round" />
      <path v-if="error" d="M62 6L54 22L66 32L55 46L63 66" stroke="#D4380D" stroke-width="2.6" stroke-linejoin="round" />
      <path v-else d="M38 32H80M38 46H64" stroke="#FFCF33" stroke-width="6" stroke-linecap="round" />
    </svg>
    <text class="load-title">{{ error || emptyText }}</text>
    <AppButton v-if="error" kind="plain" small @press="$emit('retry')">再试一次</AppButton>
    <template v-else>
      <text v-if="emptyTip" class="muted small">{{ emptyTip }}</text>
      <slot name="action" />
    </template>
  </view>

  <slot v-else />
</template>

<style scoped>
.load-bones {
  padding: 4px 0;
}

.load-bones.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 10px;
}

.pic {
  aspect-ratio: 1;
}

.text {
  height: 14px;
  margin-top: 10px;
}

.half {
  width: 55%;
}

.load-row {
  display: flex;
  gap: 12px;
  padding: 12px 0;
}

.thumb {
  width: 84px;
  height: 84px;
}

.hero {
  aspect-ratio: 1;
}

.block {
  height: 72px;
  margin-top: 14px;
}

.load-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 56px 24px;
  text-align: center;
}

.load-title {
  font-weight: 600;
}
</style>
