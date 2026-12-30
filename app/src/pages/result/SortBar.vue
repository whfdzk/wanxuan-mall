<script setup lang="ts">
import LineIcon from '@/components/LineIcon.vue'
import type { SortKey } from '@/types/search'

const props = defineProps<{ sort: SortKey; filterCount: number }>()
const emit = defineEmits<{ choose: [sort: SortKey]; filter: [] }>()

/** 价格按一下从低到高，再按一下从高到低 */
function choosePrice() {
  emit('choose', props.sort === 'priceAsc' ? 'priceDesc' : 'priceAsc')
}
</script>

<template>
  <view class="sort-bar">
    <view class="sort-one" :class="{ on: sort === 'default' }" role="button" @click="emit('choose', 'default')">综合</view>
    <view class="sort-one" :class="{ on: sort === 'sales' }" role="button" @click="emit('choose', 'sales')">销量</view>
    <view class="sort-one" :class="{ on: sort.startsWith('price') }" role="button" @click="choosePrice">
      价格
      <view class="arrows">
        <view class="arrow up" :class="{ lit: sort === 'priceAsc' }" />
        <view class="arrow down" :class="{ lit: sort === 'priceDesc' }" />
      </view>
    </view>
    <view class="grow" />
    <view class="sort-one" :class="{ on: filterCount > 0 }" role="button" @click="emit('filter')">
      <LineIcon name="filter" :size="16" />筛选<text v-if="filterCount">({{ filterCount }})</text>
    </view>
  </view>
</template>

<style scoped>
.sort-bar {
  display: flex;
  gap: 24px;
  height: 42px;
  padding: 0 14px;
}

.sort-one {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--sub);
  font-size: 14px;
  cursor: pointer;
}

.sort-one.on {
  color: var(--ink);
  font-weight: 700;
}

.arrows {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.arrow {
  width: 0;
  height: 0;
  border: 4px solid transparent;
}

.arrow.up {
  border-top: none;
  border-bottom-color: #c4c3bb;
}

.arrow.down {
  border-top-color: #c4c3bb;
  border-bottom: none;
}

.arrow.up.lit {
  border-bottom-color: var(--ink);
}

.arrow.down.lit {
  border-top-color: var(--ink);
}
</style>
