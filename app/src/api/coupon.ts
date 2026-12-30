import { get, post } from './request'
import type { Coupon, CouponStatus } from '@/types/coupon'

export const fetchCoupons = () => get<Coupon[]>('/coupons')

export const claimCoupon = (id: number) => post<unknown>(`/coupons/${id}/claim`)

export const fetchMyCoupons = (status: CouponStatus) => get<Coupon[]>('/my-coupons', { status })
