// 页面跳转都走这里，调用的地方只写路径和参数，不用自己拼问号和转义。

type Query = Record<string, string | number | boolean | null | undefined>

const TAB_PAGES = ['/pages/home/index', '/pages/category/index', '/pages/cart/index', '/pages/mine/index']
const LOGIN_PAGE = 'pages/login/index'

export function buildUrl(path: string, query: Query = {}): string {
  const text = Object.entries(query)
    .filter(([, v]) => v !== undefined && v !== null && v !== '')
    .map(([k, v]) => `${k}=${encodeURIComponent(String(v))}`)
    .join('&')
  return text ? `${path}?${text}` : path
}

/** 打开新页面，能返回 */
export function go(path: string, query?: Query) {
  if (TAB_PAGES.includes(path)) {
    uni.switchTab({ url: path })
    return
  }
  uni.navigateTo({ url: buildUrl(path, query) })
}

/** 用新页面替换当前页。提交完订单用它，免得用户点返回又回到“提交订单”再交一次 */
export function replace(path: string, query?: Query) {
  if (TAB_PAGES.includes(path)) {
    uni.switchTab({ url: path })
    return
  }
  uni.redirectTo({ url: buildUrl(path, query) })
}

/** 返回上一页。直接打开链接进来的没有上一页，就回首页 */
export function back() {
  if (getCurrentPages().length > 1) uni.navigateBack()
  else uni.reLaunch({ url: '/pages/home/index' })
}

/** 去登录。已经在登录页就不再开一个（几个接口同时 401 时会连着调用） */
let openingLogin = false
export function goLogin() {
  const pages = getCurrentPages()
  const current = pages[pages.length - 1] as { route?: string } | undefined
  if (openingLogin || current?.route === LOGIN_PAGE) return
  openingLogin = true
  // 用 navigateTo 而不是替换：原来的页面还在下面，登录完返回就是原页
  uni.navigateTo({
    url: `/${LOGIN_PAGE}`,
    complete: () => {
      openingLogin = false
    },
  })
}

/** 地址栏参数都是字符串，而且可能还带着转义，统一在这里还原 */
export function queryText(value: unknown): string {
  if (value === undefined || value === null) return ''
  try {
    return decodeURIComponent(String(value))
  } catch {
    return String(value)
  }
}
