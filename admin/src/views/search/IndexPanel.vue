<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { fetchIndex, rebuildIndex } from '@/api/search'
import EmptyHint from '@/components/EmptyHint.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import { fullTime } from '@/utils/date'
import { count, fileSize } from '@/utils/format'

const emit = defineEmits<{ changed: [] }>()

const { data, loading, error, load } = useLoader(fetchIndex)
onMounted(load)

const cells = computed(() => {
  const index = data.value
  if (!index) return []
  return [
    { text: '收了多少商品', value: count(index.docs), unit: '件' },
    { text: '一共多少个词', value: count(index.terms), unit: '个' },
    { text: '建一次要', value: count(index.buildMs), unit: '毫秒' },
    { text: '存到磁盘', value: fileSize(index.fileSize), unit: '' },
  ]
})

const { busy, run } = useAction()
async function rebuild() {
  if (!(await confirmDanger('重建索引', '把所有商品重新拆词、重新排一遍。建的时候搜索照常能用。', '重建'))) return
  const ok = await run(async () => {
    await rebuildIndex()
    return '索引重建好了'
  })
  if (!ok) return
  await load()
  emit('changed')
}
</script>

<template>
  <section class="sheet">
    <div class="sheet-head">
      <h2>倒排索引</h2>
      <span class="muted small">像书后面的词汇表：哪个词出现在哪些商品里</span>
      <span class="spacer" />
      <el-button :loading="busy" @click="rebuild">重建</el-button>
    </div>
    <EmptyHint v-if="error && !data" error title="索引信息没有加载出来" :detail="error" @retry="load" />
    <div v-else v-loading="loading && !data" class="index-body">
      <dl>
        <div v-for="cell in cells" :key="cell.text">
          <dt>{{ cell.text }}</dt>
          <dd>{{ cell.value }}<small>{{ cell.unit }}</small></dd>
        </div>
      </dl>
      <p v-if="data" class="muted small num">上次建好：{{ fullTime(data.builtAt) }}</p>
    </div>
  </section>
</template>

<style scoped>
.index-body {
  min-height: 92px;
  padding: 4px 20px 16px;
}

dl {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin: 0 0 10px;
}

dt {
  color: var(--gj-sub);
  font-size: 12px;
}

dd {
  margin: 0;
  font-family: var(--gj-font-price);
  font-size: 22px;
  font-variant-numeric: tabular-nums;
}

small {
  margin-left: 3px;
  font-family: var(--gj-font);
  font-size: 12px;
}
</style>
