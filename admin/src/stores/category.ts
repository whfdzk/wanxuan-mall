import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchCategories } from '@/api/categories'
import type { Category } from '@/api/types'

/** 类目树好几个页面都要用（商品、活动、券），取一次大家共用 */
export const useCategoryStore = defineStore('category', () => {
  const tree = ref<Category[]>([])
  const error = ref('')
  let loading: Promise<void> | null = null

  /** id → 类目，查名字、查图案代号用 */
  const byId = computed(() => {
    const map = new Map<number, Category>()
    for (const parent of tree.value) {
      map.set(parent.id, parent)
      for (const child of parent.children ?? []) map.set(child.id, child)
    }
    return map
  })

  async function reload(): Promise<void> {
    error.value = ''
    try {
      tree.value = await fetchCategories()
    } catch (e) {
      error.value = (e as Error).message
    }
  }

  /** 已经有了就不再请求；几个组件同时要，也只发一次 */
  function ensure(): Promise<void> {
    if (tree.value.length > 0) return Promise.resolve()
    loading ??= reload().finally(() => (loading = null))
    return loading
  }

  return { tree, error, byId, reload, ensure }
})
