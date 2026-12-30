import { get, post } from './request'
import type { Page, PageQuery, Stock, StockLog } from './types'

export interface StockQuery {
  keyword?: string
  /** 只看 10 件以下的 */
  low?: boolean
}

export const fetchStocks = (query: StockQuery & PageQuery) =>
  // low=false 不用传，后端没收到就当不筛
  get<Page<Stock>>('/admin/stocks', { ...query, low: query.low || null }, { silent: true })

export const adjustStock = (skuId: number, delta: number, note: string) =>
  post('/admin/stocks/adjust', { skuId, delta, note })

export const fetchStockLogs = (skuId: number, query: PageQuery) =>
  get<Page<StockLog>>(`/admin/stocks/${skuId}/logs`, query, { silent: true })
