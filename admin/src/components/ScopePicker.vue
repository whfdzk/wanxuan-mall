<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { fetchProduct, fetchProducts } from '@/api/products'
import type { ScopeType } from '@/api/types'
import { useCategoryStore } from '@/stores/category'
import { SCOPE_TYPE } from '@/utils/dict'

/** 活动和券都要选“对哪些商品有效”，做成一个组件共用 */
const type = defineModel<ScopeType>('type', { required: true })
const ids = defineModel<number[]>('ids', { required: true })
defineProps<{ disabled?: boolean }>()

const categories = useCategoryStore()
onMounted(() => categories.ensure())

interface Option {
  id: number
  label: string
}
const products = ref<Option[]>([])
const loading = ref(false)

/** 换了范围类型，之前选的 id 就不是一回事了，必须清掉 */
function changeType() {
  ids.value = []
}

async function search(keyword: string) {
  loading.value = true
  try {
    const page = await fetchProducts({ keyword: keyword.trim(), page: 1, size: 30 })
    keepPicked(page.items.map((item) => ({ id: item.id, label: item.title })))
  } catch {
    keepPicked([])
  } finally {
    loading.value = false
  }
}

/** 已经选中的要一直留在选项里，不然下拉框找不到名字，只会显示一串数字 */
function keepPicked(found: Option[]) {
  const picked = products.value.filter((item) => ids.value.includes(item.id))
  const seen = new Set(picked.map((item) => item.id))
  products.value = [...picked, ...found.filter((item) => !seen.has(item.id))]
}

/** 编辑老活动时手里只有 id，把名字补回来 */
async function loadNames() {
  if (type.value !== 'PRODUCT') return
  const missing = ids.value.filter((id) => !products.value.some((item) => item.id === id))
  const found = await Promise.all(
    missing.map((id) =>
      fetchProduct(id)
        .then((product) => ({ id, label: product.title }))
        .catch(() => ({ id, label: `商品 ${id}（没查到）` })),
    ),
  )
  products.value = [...products.value, ...found]
}
watch(ids, loadNames, { immediate: true })
</script>

<template>
  <div class="scope-picker-root">
    <el-radio-group v-model="type" :disabled="disabled" @change="changeType">
      <el-radio v-for="(text, key) in SCOPE_TYPE" :key="key" :value="key">{{ text }}</el-radio>
    </el-radio-group>
    <el-tree-select
      v-if="type === 'CATEGORY'"
      v-model="ids"
      :data="categories.tree"
      :props="{ label: 'name', children: 'children' }"
      node-key="id"
      value-key="id"
      multiple
      check-strictly
      show-checkbox
      check-on-click-node
      :disabled="disabled"
      placeholder="选类目，选了一级就包含它下面所有的"
      :no-data-text="categories.error || '还没有类目'"
    />
    <el-select
      v-else-if="type === 'PRODUCT'"
      v-model="ids"
      multiple
      filterable
      remote
      :remote-method="search"
      :loading="loading"
      :multiple-limit="50"
      :disabled="disabled"
      placeholder="输入商品名来找，最多 50 个"
      no-data-text="输入商品名来找"
    >
      <el-option v-for="item in products" :key="item.id" :value="item.id" :label="item.label" />
    </el-select>
  </div>
</template>

<style scoped>
.scope-picker-root {
  display: flex;
  flex-direction: column;
  gap: 6px;
  width: 100%;
}
</style>
