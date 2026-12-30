import { computed, ref, shallowRef } from 'vue'
import { errorText } from './ui'

/**
 * 加载数据的固定套路：加载中、出错、有数据三种状态。
 * 每个页面都要用，抽出来就不用反复写 try/catch。
 */
export function useLoad<T>(fetcher: () => Promise<T>) {
  const data = shallowRef<T | null>(null)
  const loading = ref(false)
  const error = ref('')
  let latest = 0

  /** 成功返回 true */
  async function load(): Promise<boolean> {
    // 连着点几下会发出几个请求，回来的先后不一定。
    // 记住最新一次的编号，旧请求的结果直接丢掉，免得把新结果盖了。
    const current = ++latest
    loading.value = true
    error.value = ''
    try {
      const result = await fetcher()
      if (current === latest) data.value = result
      return true
    } catch (err) {
      if (current === latest) error.value = errorText(err)
      return false
    } finally {
      if (current === latest) loading.value = false
    }
  }

  /** 第一次加载才显示骨架；后面刷新时旧内容留着，画面不闪 */
  const firstLoading = computed(() => data.value === null && !error.value)
  /** 已经有内容了，刷新失败就不用整页报错 */
  const blockError = computed(() => (data.value === null ? error.value : ''))

  return { data, loading, error, firstLoading, blockError, load }
}
