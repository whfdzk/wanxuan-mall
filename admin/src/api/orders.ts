import { get, post } from './request'
import type {
  AdminOrder,
  OrderDetail,
  OrderStatus,
  OrderType,
  Page,
  PageQuery,
  RefundItem,
  RefundPreview,
} from './types'

export interface OrderQuery {
  keyword?: string
  status?: OrderStatus | ''
  type?: OrderType | ''
}

export const fetchOrders = (query: OrderQuery & PageQuery) =>
  get<Page<AdminOrder>>('/admin/orders', query, { silent: true })

export const fetchOrder = (id: number) => get<OrderDetail>(`/admin/orders/${id}`, {}, { silent: true })

export const shipOrder = (id: number) => post(`/admin/orders/${id}/ship`)

/** 只算不退：该退多少由后端说了算，页面不自己算钱 */
export const previewRefund = (id: number, items: RefundItem[]) =>
  post<RefundPreview>(`/admin/orders/${id}/refund-preview`, { items }, { silent: true })

export const refundOrder = (id: number, items: RefundItem[]) => post(`/admin/orders/${id}/refund`, { items })
