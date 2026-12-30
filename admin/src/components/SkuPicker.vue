<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { ref } from 'vue'
import { fetchStocks } from '@/api/stocks'
import type { Stock } from '@/api/types'
import { moneyShort } from '@/utils/format'
import ProductArt from './ProductArt.vue'

/** 搜一搜，挑一个规格。挑中就交给外面，自己清空，方便接着挑下一个 */
const props = defineProps<{ picked: number[]; placeholder?: string }>()
const emit = defineEmits<{ pick: [sku: Stock] }>()

const options = ref<Stock[]>([])
const loading = ref(false)
const error = ref('')
const current = ref<number | null>(null)
let requestNo = 0

async function search(keyword = '') {
  const mine = ++requestNo
  loading.value = true
  error.value = ''
  try {
    const page = await fetchStocks({ keyword: keyword.trim(), page: 1, size: 30 })
    if (mine === requestNo) options.value = page.items
  } catch (e) {
    if (mine !== requestNo) return
    options.value = []
    error.value = (e as Error).message
  } finally {
    if (mine === requestNo) loading.value = false
  }
}

function onOpen(open: boolean) {
  if (open && options.value.length === 0) void search()
}

function choose(skuId: number) {
  const sku = options.value.find((item) => item.skuId === skuId)
  current.value = null
  if (sku && !props.picked.includes(skuId)) emit('pick', sku)
}
</script>

<template>
  <el-select
    v-model="current"
    class="sku-picker-root"
    filterable
    remote
    :remote-method="search"
    :loading="loading"
    :placeholder="placeholder ?? '输入商品名，挑一个规格'"
    :no-data-text="error || '没有找到，换个词试试'"
    :suffix-icon="Search"
    popper-class="sku-picker-popper"
    @visible-change="onOpen"
    @change="choose"
  >
    <el-option
      v-for="sku in options"
      :key="sku.skuId"
      :value="sku.skuId"
      :label="sku.title"
      :disabled="picked.includes(sku.skuId)"
    >
      <span class="option">
        <ProductArt :art="sku.art" :color="sku.color" :seed="sku.productId" :size="32" />
        <span class="title">{{ sku.title }}</span>
        <span class="muted">{{ sku.specText }}</span>
        <span class="num">¥{{ moneyShort(sku.price) }}</span>
        <span class="num muted left">{{ picked.includes(sku.skuId) ? '已选' : `剩 ${sku.stock}` }}</span>
      </span>
    </el-option>
  </el-select>
</template>

<style scoped>
.sku-picker-root {
  width: 100%;
}

.option {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 100%;
}

.title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
}

.left {
  width: 64px;
  font-size: 12px;
  text-align: right;
}
</style>

<!-- 下拉层挂在 body 上，scoped 样式够不着，所以这一条不加 scoped -->
<style>
.sku-picker-popper .el-select-dropdown__item {
  height: 44px;
}
</style>
