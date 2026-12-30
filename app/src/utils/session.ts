// 登录凭证存在浏览器本地，刷新页面后还在。
// 单独放一个文件，是因为请求封装和用户 store 都要用它，放在任何一边都会互相引用。

const TOKEN_KEY = 'wanxuan_token'

/** 登录失效时发出的通知名，App.vue 里统一监听 */
export const AUTH_LOST = 'auth-lost'

export function getToken(): string {
  return uni.getStorageSync(TOKEN_KEY) || ''
}

export function saveToken(token: string) {
  uni.setStorageSync(TOKEN_KEY, token)
}

export function removeToken() {
  uni.removeStorageSync(TOKEN_KEY)
}
