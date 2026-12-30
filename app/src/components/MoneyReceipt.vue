<script setup lang="ts">
import { computed, ref } from 'vue'
import type { ReceiptData } from '@/types/receipt'
import { yuan2 } from '@/utils/money'
import LineIcon from './LineIcon.vue'

// 小票：先列每件商品，再列每一笔优惠，最后是应付。
// 每件商品点开能看到各种优惠分别分到它头上多少钱。
const props = withDefaults(defineProps<{ data: ReceiptData; title?: string; payLabel?: string }>(), {
  title: '万选 · 结算小票',
  payLabel: '应付',
})

const canSplit = computed(() => props.data.lines.some((l) => l.discounts.length))
const showSplit = ref(false)
const pieces = computed(() => props.data.lines.reduce((sum, l) => sum + l.quantity, 0))
</script>

<template>
  <view class="slip">
    <view class="slip-edge top" />
    <view class="slip-paper mono">
      <view class="slip-title">{{ title }}</view>
      <view class="slip-dash" />

      <view v-for="line in data.lines" :key="line.key" class="slip-item">
        <view class="slip-name">{{ line.title }}</view>
        <view class="between slip-sub">
          <text class="one-line grow">{{ line.specText || '默认规格' }}</text>
          <text>{{ yuan2(line.price) }} × {{ line.quantity }}</text>
          <text class="slip-num">{{ yuan2(line.origin) }}</text>
        </view>
        <template v-if="showSplit">
          <view v-for="d in line.discounts" :key="d.rule" class="between slip-split">
            <text>└ {{ d.rule }} 分到</text>
            <text>-{{ yuan2(d.amount) }}</text>
          </view>
          <view class="between slip-split strong">
            <text>└ 这{{ line.quantity > 1 ? ` ${line.quantity} 件` : '件' }}实付</text>
            <text>{{ yuan2(line.pay) }}</text>
          </view>
        </template>
      </view>
      <view v-if="canSplit" class="slip-toggle" role="button" @click="showSplit = !showSplit">
        <text>{{ showSplit ? '收起每件分到多少' : '看优惠分到每件多少' }}</text>
        <LineIcon name="down" :size="13" :class="{ flip: showSplit }" />
      </view>

      <view class="slip-dash" />
      <view class="between"><text>原价合计（{{ pieces }} 件）</text><text>{{ yuan2(data.origin) }}</text></view>
      <view v-for="(s, i) in data.steps" :key="i" class="between slip-cut">
        <text class="grow one-line">{{ s.text ? `${s.text} ${s.rule}` : s.rule }}</text>
        <text>-{{ yuan2(s.amount) }}</text>
      </view>
      <view class="slip-dash" />
      <view class="between slip-total"><text>{{ payLabel }}</text><text>¥{{ yuan2(data.pay) }}</text></view>
      <view v-if="data.refunded" class="between slip-cut"><text>已退</text><text>-{{ yuan2(data.refunded) }}</text></view>
      <slot />
    </view>
    <view class="slip-edge bottom" />
  </view>
</template>

<style scoped>
.slip {
  margin: 4px 4px 14px;
  filter: drop-shadow(0 1px 2px rgba(60, 55, 40, 0.16));
}

.slip-paper {
  padding: 8px 14px 10px;
  background: var(--card);
  font-size: 13px;
  line-height: 1.75;
}

/* 锯齿边：每 10px 画两个小三角，拼成一排牙 */
.slip-edge {
  height: 5px;
  background-size: 10px 5px;
}

.slip-edge.top {
  background-image: conic-gradient(from 135deg at 50% 0, var(--card) 90deg, transparent 0);
}

.slip-edge.bottom {
  background-image: conic-gradient(from -45deg at 50% 100%, var(--card) 90deg, transparent 0);
}

.slip-title {
  font-size: 14px;
  font-weight: 700;
  text-align: center;
}

.slip-dash {
  margin: 6px 0;
  border-top: 1.5px dashed #cbcac1;
}

.slip-item {
  padding: 3px 0;
}

.slip-name {
  line-height: 1.45;
}

.slip-sub {
  gap: 10px;
  color: var(--sub);
}

.slip-num {
  min-width: 62px;
  color: var(--ink);
  text-align: right;
}

.slip-split {
  padding-left: 6px;
  color: var(--sub);
  font-size: 12px;
}

.slip-split.strong {
  color: var(--ink);
}

.slip-toggle {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 4px 0;
  color: var(--sub);
  font-size: 12px;
  cursor: pointer;
}

.flip {
  transform: rotate(180deg);
}

.slip-cut {
  gap: 10px;
  color: var(--price);
}

.slip-total {
  font-size: 17px;
  font-weight: 700;
}
</style>
