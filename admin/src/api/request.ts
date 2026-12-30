import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { getToken } from '@/utils/token'
import type { Page, PageQuery } from './types'

/** 后端统一的返回格式。code 是 0 才算成功 */
interface ApiBody<T> {
  code: number
  msg: string
  data: T
}

/** 带上 code，调用方需要区分错误时能用 */
export class ApiError extends Error {
  constructor(
    public readonly code: number,
    message: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

/**
 * silent：出错时不弹提示。
 * 整页数据加载失败会在页面里显示原因和重试按钮，再弹一条就重复了。
 */
export interface RequestOptions {
  silent?: boolean
}

const http = axios.create({ baseURL: '/api', timeout: 20000 })

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.set('Authorization', `Bearer ${token}`)
  return config
})

// 登录过期要做的事（清用户、跳登录页）由 main.ts 告诉这里。
// 不直接引入路由，是因为路由要用登录状态，登录状态又要发请求，互相引用会绕成一圈
let onUnauthorized: () => void = () => {}
export function setUnauthorizedHandler(handler: () => void): void {
  onUnauthorized = handler
}

function networkMessage(error: unknown): string {
  if (!axios.isAxiosError(error)) return '请求失败，请稍后再试'
  if (error.code === 'ECONNABORTED') return '服务器响应太慢，请稍后再试'
  if (error.response) return `服务器出错了（HTTP ${error.response.status}），看看后端有没有启动`
  return '连不上服务器，检查一下后端有没有启动'
}

async function request<T>(config: AxiosRequestConfig, options: RequestOptions = {}): Promise<T> {
  let body: ApiBody<T>
  try {
    body = (await http.request<ApiBody<T>>(config)).data
  } catch (error) {
    const message = networkMessage(error)
    if (!options.silent) ElMessage.error(message)
    throw new ApiError(-1, message)
  }

  if (body.code === 0) return body.data

  // HTTP 状态码固定是 200，登录过期要看返回体里的 code
  if (body.code === 401) onUnauthorized()
  const message = body.msg || '操作没有成功'
  if (!options.silent || body.code === 401) {
    // grouping：几个请求同时过期时只显示一条
    ElMessage({ type: 'error', message, grouping: true })
  }
  throw new ApiError(body.code, message)
}

/** 空串、null 不往后端传，省得后端把它当成筛选条件 */
function cleanParams(params: object): Record<string, unknown> {
  return Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined),
  )
}

export function get<T>(url: string, params: object = {}, options?: RequestOptions): Promise<T> {
  return request<T>({ method: 'GET', url, params: cleanParams(params) }, options)
}

export function post<T = null>(url: string, data?: object, options?: RequestOptions): Promise<T> {
  return request<T>({ method: 'POST', url, data }, options)
}

export function put<T = null>(url: string, data?: object, options?: RequestOptions): Promise<T> {
  return request<T>({ method: 'PUT', url, data }, options)
}

export function del<T = null>(url: string, options?: RequestOptions): Promise<T> {
  return request<T>({ method: 'DELETE', url }, options)
}

/** 把分页接口的每一页都取回来。只给数据量不大的地方用，比如类目和活动 */
export async function fetchAll<T>(load: (query: PageQuery) => Promise<Page<T>>, size = 100): Promise<T[]> {
  const all: T[] = []
  // 最多取 50 页，防止后端 total 算错时停不下来
  for (let page = 1; page <= 50; page++) {
    const result = await load({ page, size })
    all.push(...result.items)
    if (result.items.length === 0 || all.length >= result.total) break
  }
  return all
}
