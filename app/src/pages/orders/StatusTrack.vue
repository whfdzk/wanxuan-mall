<script setup lang="ts">
import { computed, ref } from 'vue'
import LineIcon, { type IconName } from '@/components/LineIcon.vue'
import type { Order } from '@/types/order'
import { shortTime } from '@/utils/time'

/** 订单走到哪一步了。正常是四步；关闭或全退的，走过的步骤后面接一个结尾 */
const props = defineProps<{ order: Order }>()

interface Step {
  name: string
  icon: IconName
  time: string | null
}

const steps = computed<Step[]>(() => {
  const o = props.order
  const all: Step[] = [
    { name: '下单', icon: 'receipt', time: o.createdAt },
    { name: '付款', icon: 'wallet', time: o.paidAt },
    { name: '发货', icon: 'truck', time: o.shippedAt },
    { name: '收货', icon: 'parcel', time: o.doneAt },
  ]
  if (o.status !== 'CLOSED' && o.status !== 'REFUNDED') return all
  // 结束的时间没有单独的字段，从最后一条流水里拿
  const endTime = o.logs?.length ? o.logs[o.logs.length - 1].createdAt : o.createdAt
  return [...all.filter((s) => s.time), { name: o.status === 'CLOSED' ? '关闭' : '已退款', icon: 'close', time: endTime }]
})

const showLogs = ref(false)
</script>

<template>
  <view class="card">
    <view class="track">
      <view v-for="s in steps" :key="s.name" class="track-step" :class="{ done: s.time }">
        <view class="track-icon"><LineIcon :name="s.icon" :size="19" /></view>
        <text class="small">{{ s.name }}</text>
        <text class="muted track-time">{{ shortTime(s.time) }}</text>
      </view>
    </view>
    <template v-if="order.logs?.length">
      <view class="link logs-toggle" role="button" @click="showLogs = !showLogs">{{ showLogs ? '收起流水' : '看每一步的流水' }}</view>
      <view v-if="showLogs" class="logs">
        <view v-for="(log, i) in order.logs" :key="i" class="log small"><text class="mono muted">{{ log.createdAt }}</text><text>{{ log.note }}</text></view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.track {
  display: flex;
}

.track-step {
  position: relative;
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  color: var(--faint);
}

/* 两步之间的连线，走到了就变实 */
.track-step + .track-step::before {
  position: absolute;
  top: 18px;
  right: calc(50% + 24px);
  left: calc(-50% + 24px);
  border-top: 2px dashed #d3d2ca;
  content: '';
}

.track-step.done {
  color: var(--ink);
}

.track-step.done + .track-step.done::before {
  border-top: 2px solid var(--ink);
}

.track-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  margin-bottom: 4px;
  background: var(--fill);
  border-radius: 50%;
}

.track-step.done .track-icon {
  background: var(--yellow);
}

.track-time {
  min-height: 17px;
  font-size: 11px;
}

.logs-toggle {
  margin-top: 8px;
}

.logs {
  margin-top: 4px;
}

.log {
  display: flex;
  gap: 10px;
  padding: 3px 0;
  font-size: 12px;
}
</style>
