import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as api from '@/api/user'
import type { LoginResult, User } from '@/types/user'
import { getToken, removeToken, saveToken } from '@/utils/session'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const user = ref<User | null>(null)
  const isLogin = computed(() => !!token.value)

  function accept(result: LoginResult) {
    // 先存到本地再改 token：token 一变，别的地方就会马上带着它发请求
    saveToken(result.token)
    user.value = result.user
    token.value = result.token
  }

  async function login(phone: string, password: string) {
    accept(await api.login(phone, password))
  }

  async function register(phone: string, password: string, nickname: string) {
    accept(await api.register(phone, password, nickname))
  }

  /** 刷新页面后内存里的用户信息没了，用存着的凭证再取一次 */
  async function restore() {
    if (!token.value || user.value) return
    try {
      user.value = await api.fetchMe()
    } catch {
      // 凭证过期会走 401 的统一处理；只是网络不通的话，先不动登录状态
    }
  }

  function clear() {
    token.value = ''
    user.value = null
    removeToken()
  }

  async function logout() {
    try {
      await api.logout()
    } catch {
      // 后端没响应也要让用户能退出，本地凭证照样清掉
    }
    clear()
  }

  return { token, user, isLogin, login, register, restore, clear, logout }
})
