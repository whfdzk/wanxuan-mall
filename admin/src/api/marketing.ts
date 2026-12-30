import { get, post, put } from './request'
import type { Coupon, CouponSave, OnOff, PriceResult, PriceTry, Promotion, PromotionSave } from './types'

// 活动：自动生效，不用领
export const fetchPromotions = () => get<Promotion[]>('/admin/promotions', {}, { silent: true })
export const createPromotion = (data: PromotionSave) => post('/admin/promotions', data)
export const updatePromotion = (id: number, data: PromotionSave) => put(`/admin/promotions/${id}`, data)
export const setPromotionStatus = (id: number, status: OnOff) => put(`/admin/promotions/${id}/status`, { status })

// 优惠券：要用户自己领
export const fetchCoupons = () => get<Coupon[]>('/admin/coupons', {}, { silent: true })
export const createCoupon = (data: CouponSave) => post('/admin/coupons', data)
export const updateCoupon = (id: number, data: CouponSave) => put(`/admin/coupons/${id}`, data)
export const setCouponStatus = (id: number, status: OnOff) => put(`/admin/coupons/${id}/status`, { status })

/** 试算：不下单，只看这几件按现在的活动加一张券要多少钱 */
export const tryPrice = (data: PriceTry) => post<PriceResult>('/admin/price/try', data, { silent: true })
