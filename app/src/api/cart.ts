import { del, get, post, put } from './request'
import type { CartItem } from '@/types/cart'

export const fetchCart = () => get<CartItem[]>('/cart')

export const addToCart = (skuId: number, quantity: number) => post<unknown>('/cart', { skuId, quantity })

/** 数量和勾选可以只传一个 */
export const updateCartItem = (id: number, change: { quantity?: number; checked?: boolean }) => put<unknown>(`/cart/${id}`, change)

export const checkAllCart = (checked: boolean) => put<unknown>('/cart/check-all', { checked })

export const removeCartItems = (ids: number[]) => del<unknown>(`/cart?ids=${ids.join(',')}`)
