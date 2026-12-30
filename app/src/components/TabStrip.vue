<script setup lang="ts" generic="K extends string">
/** 一排页签，选中的下面画一笔黄线 */
defineProps<{ tabs: { key: K; name: string; count?: number }[]; active: K }>()
const emit = defineEmits<{ choose: [key: K] }>()
</script>

<template>
  <view class="tab-strip">
    <view v-for="t in tabs" :key="t.key" class="tab-one" :class="{ on: t.key === active }" role="tab" @click="emit('choose', t.key)">
      <text>{{ t.name }}</text>
      <text v-if="t.count !== undefined" class="tab-count">{{ t.count }}</text>
    </view>
  </view>
</template>

<style scoped>
.tab-strip {
  display: flex;
  overflow-x: auto;
  gap: 22px;
  padding: 0 14px;
  scrollbar-width: none;
}

.tab-one {
  position: relative;
  flex: none;
  padding: 9px 0 11px;
  color: var(--sub);
  cursor: pointer;
}

.tab-one.on {
  color: var(--ink);
  font-weight: 700;
}

.tab-one.on::after {
  position: absolute;
  right: 0;
  bottom: 4px;
  left: 0;
  height: 4px;
  background: var(--yellow);
  border-radius: 2px;
  content: '';
}

.tab-count {
  margin-left: 3px;
  font-size: 12px;
}
</style>
