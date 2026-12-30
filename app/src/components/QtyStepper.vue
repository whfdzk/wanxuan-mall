<script setup lang="ts">
import LineIcon from './LineIcon.vue'

/** 数量加减。min 可以设成 0，退款时“这件不退”就是 0 */
const props = withDefaults(defineProps<{ value: number; min?: number; max: number }>(), { min: 1 })
const emit = defineEmits<{ update: [value: number]; limit: [] }>()

function step(by: number) {
  const next = props.value + by
  if (next < props.min) return
  // 超过上限时告诉外面，由外面说清楚是库存不够还是别的原因
  if (next > props.max) emit('limit')
  else emit('update', next)
}
</script>

<template>
  <view class="qty" @click.stop>
    <view class="qty-btn" :class="{ off: value <= min }" role="button" aria-label="减一件" @click="step(-1)"><LineIcon name="minus" :size="15" /></view>
    <text class="qty-num mono">{{ value }}</text>
    <view class="qty-btn" :class="{ off: value >= max }" role="button" aria-label="加一件" @click="step(1)"><LineIcon name="plus" :size="15" /></view>
  </view>
</template>

<style scoped>
.qty {
  display: inline-flex;
  align-items: center;
  flex: none;
  height: 32px;
  border: 1.5px solid var(--ink);
  border-radius: 4px;
}

.qty-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 100%;
  cursor: pointer;
}

.qty-btn.off {
  color: #c4c3bb;
}

.qty-num {
  min-width: 26px;
  font-size: 15px;
  text-align: center;
}
</style>
