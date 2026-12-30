import { computed, ref, shallowRef } from 'vue'
import type { PageResult } from '@/types/product'
import { errorText } from './ui'

/** 一页一页往下加载的列表。fetcher 收页码，返回那一页 */
export function usePaged<T, R extends PageResult<T> = PageResult<T>>(fetcher: (page: number) => Promise<R>) {
  const items = shallowRef<T[]>([])
  const total = ref(0)
  /** 最近一次返回的整个结果，除了列表还带着筛选计数之类的东西 */
  const extra = shallowRef<R | null>(null)
  const loading = ref(false)
  /** 正在从第一页重来（换了条件），页面可以把旧内容变淡 */
  const refreshing = ref(false)
  const error = ref('')
  const started = ref(false)
  const noMore = ref(false)
  let page = 0
  let latest = 0

  async function fetchPage(target: number) {
    // 换了筛选条件会从第一页重来，这时上一个条件的第三页可能才回来，要丢掉
    const current = ++latest
    loading.value = true
    refreshing.value = target === 1
    error.value = ''
    try {
      const result = await fetcher(target)
      if (current !== latest) return
      items.value = target === 1 ? result.items : items.value.concat(result.items)
      total.value = result.total
      extra.value = result
      page = target
      // 后端说有 100 条、这一页却是空的，也当成到底了，不然会一直往下要
      noMore.value = result.items.length === 0 || items.value.length >= result.total
    } catch (err) {
      if (current === latest) error.value = errorText(err)
    } finally {
      if (current === latest) {
        loading.value = false
        refreshing.value = false
        started.value = true
      }
    }
  }

  /** 从第一页重新来。旧内容先留着，新结果到了再换掉，画面不闪 */
  const reload = () => fetchPage(1)

  /** 滚到底时调用 */
  function more() {
    if (loading.value || noMore.value || error.value || !started.value) return
    fetchPage(page + 1)
  }

  /** 出错后重试刚才那一页 */
  const retry = () => fetchPage(page + 1)

  const firstLoading = computed(() => !started.value)
  const blockError = computed(() => (items.value.length ? '' : error.value))
  const empty = computed(() => started.value && !loading.value && !error.value && items.value.length === 0)

  return { items, total, extra, loading, refreshing, error, noMore, firstLoading, blockError, empty, reload, more, retry }
}
