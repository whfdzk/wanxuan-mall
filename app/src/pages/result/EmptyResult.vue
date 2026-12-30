<script setup lang="ts">
import AppButton from '@/components/AppButton.vue'
import LoadView from '@/components/LoadView.vue'
import { go, replace } from '@/utils/nav'

/** 什么都没找到时，别只说“没有”，要告诉用户接下来能怎么办 */
defineProps<{ q: string; hasFilter: boolean }>()
defineEmits<{ clear: [] }>()
</script>

<template>
  <LoadView
    empty
    :empty-text="q ? `没找到“${q}”` : '这一格还没摆东西'"
    :empty-tip="hasFilter ? '可能是条件选多了，去掉几个再看看。' : '换个短一点、常见一点的词，或者直接说给导购听。'"
  >
    <template #action>
      <view class="ways">
        <AppButton v-if="hasFilter" small @press="$emit('clear')">去掉全部条件</AppButton>
        <AppButton v-else small @press="go('/pages/search/index', { from: 'result' })">换个词搜</AppButton>
        <AppButton kind="plain" small @press="go('/pages/guide/index', { text: q })">问问 AI 导购</AppButton>
        <AppButton kind="plain" small @press="replace('/pages/category/index')">去分类逛逛</AppButton>
      </view>
    </template>
  </LoadView>
</template>

<style scoped>
.ways {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin-top: 6px;
}
</style>
