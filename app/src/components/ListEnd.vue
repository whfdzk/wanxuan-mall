<script setup lang="ts">
/** 长列表最下面的一行字：正在加载、出错重试、到底了 */
defineProps<{ loading: boolean; error: string; noMore: boolean }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <view class="list-end muted small">
    <text v-if="error" class="list-end-retry" role="button" @click="$emit('retry')">{{ error }}，点这里重试</text>
    <text v-else-if="loading">正在搬货…</text>
    <text v-else-if="noMore">到底了</text>
  </view>
</template>

<style scoped>
.list-end {
  min-height: 48px;
  padding: 14px 0;
  text-align: center;
}

.list-end-retry {
  text-decoration: underline;
  cursor: pointer;
}
</style>
