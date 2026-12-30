<script setup lang="ts">
import type { AiMode } from '@/types/ai'

/** 没配模型密钥时，AI 的回答是按规则拼出来的，要明说 */
defineProps<{ mode?: AiMode }>()
</script>

<template>
  <text v-if="mode === 'demo'" class="demo-badge">演示模式</text>
</template>

<style scoped>
.demo-badge {
  padding: 1px 6px;
  border: 1px dashed var(--sub);
  border-radius: 3px;
  color: var(--sub);
  font-size: 11px;
}
</style>
