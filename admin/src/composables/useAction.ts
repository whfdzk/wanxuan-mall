import { ElMessage, ElMessageBox } from 'element-plus'
import { ref } from 'vue'

/** 危险操作先问一句。点了取消返回 false，不抛错 */
export async function confirmDanger(title: string, message: string, okText: string): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: okText,
      cancelButtonText: '再想想',
      confirmButtonClass: 'el-button--danger',
      type: 'warning',
      autofocus: false,
    })
    return true
  } catch {
    return false
  }
}

/** 提交类操作：执行时按钮转圈，成功后提示。失败的提示由请求封装统一弹 */
export function useAction() {
  const busy = ref(false)

  async function run(action: () => Promise<string | void>): Promise<boolean> {
    if (busy.value) return false
    busy.value = true
    try {
      const message = await action()
      if (message) ElMessage.success(message)
      return true
    } catch {
      return false
    } finally {
      busy.value = false
    }
  }

  return { busy, run }
}
