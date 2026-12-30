<script setup lang="ts">
/** 没数据和出错共用：说清楚怎么回事，再给个能点的下一步 */
defineProps<{ title: string; detail?: string; error?: boolean }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <div class="empty-hint-root" :role="error ? 'alert' : undefined">
    <!-- 一张空白价签；出错时画一道叉 -->
    <svg width="72" height="48" viewBox="0 0 72 48" aria-hidden="true">
      <path fill="#FFFFFF" stroke="#C4C3BE" stroke-width="1.5" d="M14 2h56v44H2V14z" />
      <circle cx="14" cy="24" r="3" fill="none" stroke="#C4C3BE" stroke-width="1.5" />
      <path v-if="error" stroke="#D4380D" stroke-width="2" stroke-linecap="round" d="M36 17l14 14M50 17L36 31" />
      <path v-else stroke="#C4C3BE" stroke-width="1.5" stroke-dasharray="3 4" d="M28 19h30M28 29h20" />
    </svg>
    <p class="title">{{ title }}</p>
    <p v-if="detail" class="detail">{{ detail }}</p>
    <div class="actions">
      <el-button v-if="error" size="small" @click="$emit('retry')">重新加载</el-button>
      <slot />
    </div>
  </div>
</template>

<style scoped>
.empty-hint-root {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 16px;
  line-height: 1.6;
  text-align: center;
}

.title {
  margin-top: 14px;
  color: var(--gj-text);
  font-size: 14px;
}

.detail {
  max-width: 460px;
  color: var(--gj-sub);
  font-size: 12px;
}

.actions:not(:empty) {
  margin-top: 12px;
}
</style>
