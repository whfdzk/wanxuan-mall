import { ref } from 'vue'
import { toastError } from './ui'

/**
 * 提交类按钮用它包一层：正在提交时再点没反应，出错自动提示。
 * 返回 busy 给按钮显示“提交中”。
 */
export function useSubmit<A extends unknown[]>(action: (...args: A) => Promise<unknown>) {
  const busy = ref(false)

  async function submit(...args: A) {
    if (busy.value) return
    busy.value = true
    try {
      await action(...args)
    } catch (err) {
      toastError(err)
    } finally {
      busy.value = false
    }
  }

  return { busy, submit }
}
