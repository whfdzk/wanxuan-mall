import { ApiError } from '@/api/request'

export function toast(title: string) {
  uni.showToast({ title, icon: 'none', duration: 2200 })
}

/** 把错误说给用户听。401 已经自动跳登录页了，不用再弹一次 */
export function toastError(err: unknown) {
  if (err instanceof ApiError && err.code === 401) return
  toast(errorText(err))
}

export function errorText(err: unknown): string {
  return err instanceof Error ? err.message : '出了点问题，请重试'
}

/** 弹出确认框，点确定返回 true */
export function confirmBox(title: string, content: string, confirmText = '确定'): Promise<boolean> {
  return new Promise((resolve) => {
    uni.showModal({
      title,
      content,
      confirmText,
      cancelText: '再想想',
      confirmColor: '#1D1D1F',
      cancelColor: '#6F6E68',
      success: (res) => resolve(res.confirm),
      fail: () => resolve(false),
    })
  })
}
