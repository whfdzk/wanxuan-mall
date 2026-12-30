<script setup lang="ts">
import { computed } from 'vue'
import type { SeckillBoard } from '@/api/types'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import { count } from '@/utils/format'

/** 黑板：剩余件数写得最大，下面两根柱子是数据库和 Redis 各自记的库存 */
const props = defineProps<{ board: SeckillBoard }>()

const height = (value: number) => {
  if (props.board.total <= 0) return '0%'
  return `${Math.max(0, Math.min(100, (value / props.board.total) * 100))}%`
}

const gap = computed(() => (props.board.redisStock === null ? 0 : props.board.dbStock - props.board.redisStock))
const gapText = computed(() => {
  if (props.board.redisStock === null) return '前两版不用 Redis，只有数据库这一份库存'
  if (gap.value === 0) return '两边一样'
  // Redis 先扣，数据库排着队慢慢扣，所以抢的时候 Redis 更少是正常的
  return gap.value > 0
    ? `Redis 少 ${gap.value} 件：先在 Redis 里扣了，订单还在排队往数据库里写`
    : `Redis 多 ${-gap.value} 件：不正常，对一次账`
})
</script>

<template>
  <section class="board-stock">
    <div class="goods">
      <ProductArt :art="board.item.art" :color="board.item.color" :seed="board.item.productId" :size="56" />
      <div>
        <p class="title">{{ board.item.title }}</p>
        <p class="spec">{{ board.item.specText }}</p>
      </div>
      <PriceTag :fen="board.item.price" size="large" class="tag" />
    </div>

    <div class="left">
      <p>还剩</p>
      <strong>{{ count(board.item.left) }}</strong>
      <p>一共 {{ count(board.total) }} 件</p>
    </div>

    <div class="columns">
      <div class="column">
        <span class="value">{{ count(board.dbStock) }}</span>
        <span class="tube"><i :style="{ height: height(board.dbStock) }" /></span>
        <span class="label">数据库库存</span>
      </div>
      <div class="column">
        <span class="value">{{ board.redisStock === null ? '—' : count(board.redisStock) }}</span>
        <span class="tube" :class="{ none: board.redisStock === null }">
          <i class="redis" :style="{ height: height(board.redisStock ?? 0) }" />
        </span>
        <span class="label">Redis 库存</span>
      </div>
      <p class="gap" :class="{ bad: gap < 0 }">{{ gapText }}</p>
    </div>
  </section>
</template>

<style scoped>
.board-stock {
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding: 24px 28px;
  color: #ffffff;
  background: var(--gj-ink);
}

.goods {
  display: flex;
  align-items: center;
  gap: 14px;
}

.goods > div {
  flex: 1;
  min-width: 0;
}

.title {
  overflow: hidden;
  font-size: 15px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.spec,
.left p,
.label {
  color: #a8a79f;
  font-size: 13px;
}

/* 小孔要透出后面的黑板 */
.tag {
  --hole: var(--gj-ink);
}

.left strong {
  display: block;
  color: var(--gj-yellow);
  font-family: var(--gj-font-price);
  font-size: 132px;
  font-variant-numeric: tabular-nums;
  font-weight: 600;
  line-height: 1.05;
}

.columns {
  display: grid;
  flex: 1;
  grid-template-columns: 1fr 1fr;
  gap: 12px 28px;
}

.column {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.value {
  font-family: var(--gj-font-price);
  font-size: 30px;
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
}

.tube {
  display: flex;
  flex: 1;
  align-items: flex-end;
  width: 100%;
  min-height: 150px;
  background: #2e2e31;
}

.none {
  background: none;
  border: 1px dashed #55554f;
}

.tube i {
  width: 100%;
  background: #ffffff;
  transition: height 0.4s;
}

.tube .redis {
  background: var(--gj-yellow);
}

.gap {
  grid-column: 1 / -1;
  min-height: 42px;
  color: #d3d2ca;
  font-size: 13px;
}

.gap.bad {
  color: #ff8a66;
}
</style>
