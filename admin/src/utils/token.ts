// 登录凭证存在浏览器本地，刷新页面不用重新登录
const KEY = 'wanxuan-admin-token'

export function getToken(): string {
  return localStorage.getItem(KEY) ?? ''
}

export function setToken(token: string): void {
  localStorage.setItem(KEY, token)
}

export function clearToken(): void {
  localStorage.removeItem(KEY)
}
