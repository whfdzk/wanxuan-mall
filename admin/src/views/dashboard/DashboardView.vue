<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchDashboard } from '@/api/dashboard'
import BaseChart from '@/components/BaseChart.vue'
import EmptyHint from '@/components/EmptyHint.vue'
import { useLoader } from '@/composables/useLoader'
import { barOption } from '@/utils/echarts'
import { count } from '@/utils/format'
import CategorySales from './CategorySales.vue'
import TodayNumbers from './TodayNumbers.vue'
import TopProducts from './TopProducts.vue'

const { data, loading, error, load } = useLoader(fetchDashboard)
onMounted(load)

/** 两张图共用一个开关：看卖了多少钱，还是看多少单 */
const measure = ref<'amount' | 'orders'>('amount')
const unit = computed(() => (measure.value === 'amount' ? '元' : '单'))
const format = (value: number) => (measure.value === 'amount' ? `${count(value)} 元` : `${value} 单`)
const pick = (item: { orders: number; amount: number }) =>
  measure.value === 'amount' ? item.amount / 100 : item.orders

const hourOption = computed(() => {
  // 后端只给有单的小时也没关系，这里补齐 24 根柱子，横轴才是一整天
  const byHour = new Map((data.value?.hours ?? []).map((item) => [Number.parseInt(String(item.hour), 10), item]))
  const values = Array.from({ length: 24 }, (_, hour) => {
    const item = byHour.get(hour)
    return item ? pick(item) : 0
  })
  return barOption({
    labels: values.map((_, hour) => `${hour} 点`),
    values,
    format,
    highlight: new Date().getHours(),
  })
})

const dayOption = computed(() => {
  const days = data.value?.days ?? []
  return barOption({
    labels: days.map((item) => item.date.slice(5)),
    values: days.map(pick),
    format,
    highlight: days.length - 1,
  })
})
</script>

<template>
  <section v-if="error && !data" class="sheet">
    <EmptyHint error title="今天的数字没有加载出来" :detail="error" @retry="load" />
  </section>
  <div v-else v-loading="loading && !data" class="board">
    <template v-if="data">
      <TodayNumbers :cards="data.cards" />

      <section class="sheet charts">
        <div class="sheet-head">
          <h2>什么时候卖得好</h2>
          <span class="muted small">单位：{{ unit }}，黄色是现在这个小时和今天</span>
          <span class="spacer" />
          <el-radio-group v-model="measure" size="small">
            <el-radio-button value="amount">成交额</el-radio-button>
            <el-radio-button value="orders">订单数</el-radio-button>
          </el-radio-group>
        </div>
        <div class="pair">
          <figure>
            <figcaption>今天，按小时</figcaption>
            <BaseChart :option="hourOption" :height="220" />
          </figure>
          <figure>
            <figcaption>近 7 天</figcaption>
            <BaseChart :option="dayOption" :height="220" />
          </figure>
        </div>
      </section>

      <div class="lists">
        <CategorySales :items="data.categories" />
        <TopProducts :items="data.top" />
      </div>
    </template>
  </div>
</template>

<style scoped>
.board {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 420px;
}

.pair {
  display: grid;
  grid-template-columns: 1.7fr 1fr;
  gap: 32px;
  padding: 4px 20px 18px;
}

figure {
  min-width: 0;
  margin: 0;
}

figcaption {
  color: var(--gj-sub);
  font-size: 12px;
}

.lists {
  display: grid;
  grid-template-columns: 1fr 1.35fr;
  gap: 16px;
  align-items: start;
}
</style>
