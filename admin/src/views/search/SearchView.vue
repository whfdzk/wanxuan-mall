<script setup lang="ts">
import { ref } from 'vue'
import IndexPanel from './IndexPanel.vue'
import SynonymPanel from './SynonymPanel.vue'
import TrySearch from './TrySearch.vue'

/** 左边改了同义词或重建了索引，右边正在试的词要自动重搜一次，马上看到变化 */
const changes = ref(0)
</script>

<template>
  <div class="search-page">
    <div class="left">
      <IndexPanel @changed="changes++" />
      <SynonymPanel @changed="changes++" />
    </div>
    <TrySearch :changes="changes" />
  </div>
</template>

<style scoped>
.search-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.left {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
</style>
