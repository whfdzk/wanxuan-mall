import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as authApi from '@/api/auth'
import type { User } from '@/api/types'
import { clearToken, getToken, setToken } from '@/utils/token'

export const useUserStore = defineStore('user', () => {
  const user = ref<User | null>(null)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  async function login(phone: string, password: string): Promise<void> {
    const result = await authApi.login(phone, password)
    // 普通用户的账号密码也能登录成功，但管理端的接口全会报没权限，不如在门口就说清楚
    if (result.user.role !== 'ADMIN') throw new Error('这个账号不是管理员，进不了管理端')
    setToken(result.token)
    user.value = result.user
  }

  /** 刷新页面后内存里的用户没了，凭证还在，用它把用户信息要回来 */
  async function restore(): Promise<boolean> {
    if (user.value) return isAdmin.value
    if (!getToken()) return false
    user.value = await authApi.fetchMe()
    return isAdmin.value
  }

  function clear(): void {
    clearToken()
    user.value = null
  }

  async function logout(): Promise<void> {
    try {
      await authApi.logout()
    } catch {
      // 通知后端失败也要让人退出去
    }
    clear()
  }

  return { user, isAdmin, login, restore, clear, logout }
})
