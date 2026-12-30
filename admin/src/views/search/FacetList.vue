<script setup lang="ts">
import { count } from '@/utils/format'

/** 用户端筛选栏上的一行：每一项后面跟着“选了它还剩几件” */
defineProps<{ title: string; items: { name: string; count: number; dot?: string }[] }>()
</script>

<template>
  <div class="facet-list">
    <span class="muted">{{ title }}</span>
    <ul>
      <li v-for="item in items.slice(0, 12)" :key="item.name">
        <i v-if="item.dot" :style="{ background: item.dot }" />{{ item.name }}<b class="num">{{ count(item.count) }}</b>
      </li>
      <li v-if="items.length > 12" class="muted">还有 {{ items.length - 12 }} 项</li>
    </ul>
  </div>
</template>

<style scoped>
.facet-list {
  display: grid;
  grid-template-columns: 44px 1fr;
  gap: 8px;
  padding: 7px 0;
  font-size: 13px;
  border-bottom: 1px dashed var(--gj-line);
}

ul {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 18px;
  margin: 0;
  padding: 0;
  list-style: none;
}

li {
  display: inline-flex;
  align-items: center;
}

i {
  width: 11px;
  height: 11px;
  margin-right: 5px;
  border: 1px solid rgb(29 29 31 / 22%);
  border-radius: 50%;
}

b {
  margin-left: 5px;
  color: var(--gj-price);
  font-weight: 500;
}
</style>
