import { ref, shallowRef } from 'vue'

/**
 * 加载一份数据：数据、加载中、报错三样一起管。
 * 重新加载时保留旧数据，页面不会先闪成空白。
 */
export function useLoader<T, A extends unknown[]>(fetcher: (...args: A) => Promise<T>) {
  const data = shallowRef<T | null>(null)
  const loading = ref(false)
  const error = ref('')
  let requestNo = 0

  async function load(...args: A): Promise<void> {
    const current = ++requestNo
    loading.value = true
    error.value = ''
    try {
      const result = await fetcher(...args)
      // 等的时候又发了新请求，这份就作废
      if (current === requestNo) data.value = result
    } catch (e) {
      if (current === requestNo) error.value = (e as Error).message
    } finally {
      if (current === requestNo) loading.value = false
    }
  }

  return { data, loading, error, load }
}
