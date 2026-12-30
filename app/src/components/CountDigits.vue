<script setup lang="ts">
import { computed } from 'vue'
import { splitSeconds } from '@/utils/time'

/** 倒计时的三组数字，像翻牌钟 */
const props = defineProps<{ seconds: number | null; dark?: boolean }>()
const parts = computed(() => splitSeconds(props.seconds ?? 0))
</script>

<template>
  <view class="digits mono" :class="{ dark }">
    <template v-for="(part, i) in parts" :key="i">
      <text v-if="i" class="digits-colon">:</text>
      <text class="digits-one">{{ part }}</text>
    </template>
  </view>
</template>

<style scoped>
.digits {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 14px;
  font-weight: 700;
}

.digits-one {
  min-width: 25px;
  padding: 0 3px;
  background: var(--yellow);
  border-radius: 3px;
  color: var(--ink);
  line-height: 23px;
  text-align: center;
}

.digits.dark .digits-one {
  background: var(--ink);
  color: #fff;
}
</style>
