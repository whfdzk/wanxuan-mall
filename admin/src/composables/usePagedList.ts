import { ref, shallowRef, type Ref } from 'vue'
import type { Page, PageQuery } from '@/api/types'

/**
 * 带筛选和翻页的列表都长一个样：查询条件、页码、总数、加载中、报错。
 * 抽到这里，每个列表页只管自己的条件和表格。
 */
export function usePagedList<T, Q extends object>(
  fetcher: (query: Q & PageQuery) => Promise<Page<T>>,
  initialQuery: () => Q,
  pageSize = 20,
) {
  const query = ref(initialQuery()) as Ref<Q>
  const page = ref(1)
  const size = ref(pageSize)
  const total = ref(0)
  const items = shallowRef<T[]>([])
  const loading = ref(false)
  const error = ref('')
  let requestNo = 0

  async function load(): Promise<void> {
    // 连着点两次查询时，先发的可能后回来。记个序号，只认最后一次的结果
    const current = ++requestNo
    loading.value = true
    error.value = ''
    try {
      const result = await fetcher({ ...query.value, page: page.value, size: size.value })
      if (current !== requestNo) return
      items.value = result.items
      total.value = result.total
      // 删掉最后一页的最后一条后，这一页就空了，往前退一页
      if (result.items.length === 0 && page.value > 1) {
        page.value--
        await load()
      }
    } catch (e) {
      if (current !== requestNo) return
      items.value = []
      total.value = 0
      error.value = (e as Error).message
    } finally {
      if (current === requestNo) loading.value = false
    }
  }

  /** 改了条件要回到第一页，不然可能停在一个不存在的页码上 */
  function search(): void {
    page.value = 1
    void load()
  }

  function reset(): void {
    query.value = initialQuery()
    search()
  }

  return { query, page, size, total, items, loading, error, load, search, reset }
}
