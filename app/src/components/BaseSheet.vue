<script setup lang="ts">
import LineIcon from './LineIcon.vue'

/** 从底部升起来的面板 */
defineProps<{ show: boolean; title: string }>()
const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <view v-if="show" class="sheet-mask" @click="emit('close')">
    <!-- .stop：点面板里面不算点遮罩，不然一点就关了 -->
    <view class="sheet-panel" @click.stop>
      <view class="sheet-head between">
        <text class="marker">{{ title }}</text>
        <view class="sheet-close" role="button" aria-label="关闭" @click="emit('close')"><LineIcon name="close" /></view>
      </view>
      <view class="sheet-body"><slot /></view>
      <view v-if="$slots.footer" class="sheet-foot"><slot name="footer" /></view>
    </view>
  </view>
</template>

<style scoped>
.sheet-mask {
  position: fixed;
  inset: 0;
  z-index: 999;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(29, 29, 31, 0.5);
}

.sheet-panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: 480px;
  max-height: 84vh;
  background: var(--card);
  border-radius: 10px 10px 0 0;
  animation: sheet-up 0.2s ease-out;
}

.sheet-head {
  padding: 14px 16px 8px;
}

.sheet-close {
  padding: 6px;
  margin-right: -6px;
  color: var(--sub);
  cursor: pointer;
}

.sheet-body {
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 8px 16px 18px;
}

.sheet-foot {
  display: flex;
  gap: 10px;
  padding: 10px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
}

@keyframes sheet-up {
  from {
    transform: translateY(32px);
    opacity: 0;
  }
}
</style>
