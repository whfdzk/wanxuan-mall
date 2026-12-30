import { syncClock } from '@/utils/serverClock'
import { AUTH_LOST, getToken } from '@/utils/session'

/** 后端统一的返回格式，code 是 0 才算成功 */
interface ApiResult<T> {
  code: number
  msg: string
  data: T
}

/** 网络不通时用的错误码，和后端的业务错误码区分开 */
export const NETWORK_ERROR = -1

export class ApiError extends Error {
  constructor(
    public code: number,
    message: string,
  ) {
    super(message)
  }
}

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'
type Params = Record<string, unknown>

/** 没填的查询条件不发出去，不然地址里会出现 brands=undefined */
function dropEmpty(params: Params): Params {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''))
}

/** 每个响应头里都带着服务器的时间，顺手拿来对表，倒计时就不怕手机时间不准 */
function readServerTime(header: Record<string, string> | undefined) {
  const text = header?.date ?? header?.Date
  const time = text ? Date.parse(text) : NaN
  if (!Number.isNaN(time)) syncClock(time)
}

function request<T>(method: Method, path: string, data: Params = {}): Promise<T> {
  const token = getToken()

  return new Promise<T>((resolve, reject) => {
    uni.request({
      // 只写 /api 开头的相对地址：开发时由 vite 转发，上线后由静态服务器转发
      url: `/api${path}`,
      method,
      data: method === 'GET' ? dropEmpty(data) : data,
      header: token ? { Authorization: `Bearer ${token}` } : {},
      timeout: 15000,
      success: (res) => {
        readServerTime(res.header)
        const body = res.data as unknown as ApiResult<T>
        if (!body || typeof body.code !== 'number') {
          // 后端没起来时，转发服务会返回一段网页或空内容，不是我们约定的格式
          reject(new ApiError(NETWORK_ERROR, '服务暂时连不上，请稍后再试'))
          return
        }
        if (body.code === 0) {
          resolve(body.data)
          return
        }
        if (body.code === 401) uni.$emit(AUTH_LOST)
        reject(new ApiError(body.code, body.msg || '操作没成功，请重试'))
      },
      fail: () => reject(new ApiError(NETWORK_ERROR, '网络不通，请检查后重试')),
    })
  })
}

export const get = <T>(path: string, params?: Params) => request<T>('GET', path, params)
export const post = <T>(path: string, body?: Params) => request<T>('POST', path, body)
export const put = <T>(path: string, body?: Params) => request<T>('PUT', path, body)
export const del = <T>(path: string) => request<T>('DELETE', path)
