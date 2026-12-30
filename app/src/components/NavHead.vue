<script setup lang="ts">
import { back } from '@/utils/nav'
import LineIcon from './LineIcon.vue'

withDefaults(defineProps<{ title?: string; canBack?: boolean }>(), { title: '', canBack: true })
</script>

<template>
  <view class="nav-head">
    <view v-if="canBack" class="nav-head-back" role="button" aria-label="返回" @click="back()">
      <LineIcon name="back" :size="22" />
    </view>
    <view class="nav-head-title one-line">
      <slot>{{ title }}</slot>
    </view>
    <view class="nav-head-right"><slot name="right" /></view>
  </view>
</template>

<style scoped>
.nav-head {
  position: sticky;
  top: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  height: 50px;
  padding: 0 14px;
  background: var(--bg);
}

.nav-head-back {
  display: flex;
  align-items: center;
  width: 34px;
  height: 50px;
  margin-left: -4px;
  cursor: pointer;
}

.nav-head-title {
  flex: 1;
  min-width: 0;
  font-size: 18px;
  font-weight: 700;
}

.nav-head-right {
  flex: none;
}
</style>
