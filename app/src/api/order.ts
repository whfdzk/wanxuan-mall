import { get, post } from './request'
import type { BuyItem } from '@/types/cart'
import type { CreateOrderForm, Order, OrderStatus, PayBill, RefundItem, RefundPreview } from '@/types/order'
import type { PricePreview } from '@/types/price'
import type { PageResult } from '@/types/product'

/** 算价。autoCoupon 为 true 时由后端挑最省的一张券 */
export const previewPrice = (items: BuyItem[], userCouponId: number | null, autoCoupon: boolean) =>
  post<PricePreview>('/price/preview', { items, userCouponId, autoCoupon })

export const createOrder = (form: CreateOrderForm) => post<{ orderId: number; pay: number }>('/orders', { ...form })

export const fetchOrders = (status: OrderStatus | '', page: number, size = 10) =>
  get<PageResult<Order>>('/orders', { status, page, size })

export const fetchOrder = (id: number) => get<Order>(`/orders/${id}`)

export const cancelOrder = (id: number) => post<null>(`/orders/${id}/cancel`)

export const confirmOrder = (id: number) => post<null>(`/orders/${id}/confirm`)

export const previewRefund = (id: number, items: RefundItem[]) => post<RefundPreview>(`/orders/${id}/refund-preview`, { items })

export const refundOrder = (id: number, items: RefundItem[]) => post<unknown>(`/orders/${id}/refund`, { items })

/** 同一单重复调用，拿到的是同一张付款单 */
export const createPay = (orderId: number) => post<PayBill>('/pay/create', { orderId })

/** 模拟付款渠道：相当于在付款软件里点了“确认付款” */
export const confirmMockPay = (payNo: string) => post<{ success: boolean; message: string }>(`/pay/mock/${payNo}/confirm`)
