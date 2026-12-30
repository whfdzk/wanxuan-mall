import { ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchHome } from '@/api/product'
import type { Category } from '@/types/product'

/** 类目树。首页和分类页都要用，一个页面取到了另一个就不用再取 */
export const useCatalogStore = defineStore('catalog', () => {
  const categories = ref<Category[]>([])

  async function ensure(): Promise<Category[]> {
    if (!categories.value.length) categories.value = (await fetchHome()).categories
    return categories.value
  }

  return { categories, ensure }
})
