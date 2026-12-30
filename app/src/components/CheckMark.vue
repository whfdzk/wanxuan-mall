<script setup lang="ts">
import LineIcon from './LineIcon.vue'

/** 方形勾选框，像在清单上打勾 */
defineProps<{ on: boolean; disabled?: boolean }>()
</script>

<template>
  <view class="check-mark" :class="{ on, disabled }"><LineIcon v-if="on" name="check" :size="15" /></view>
</template>

<style scoped>
.check-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 21px;
  height: 21px;
  background: var(--card);
  border: 1.5px solid var(--ink);
  border-radius: 4px;
}

.check-mark.on {
  background: var(--yellow);
}

.check-mark.disabled {
  background: var(--fill);
  border-color: var(--line);
}
</style>
