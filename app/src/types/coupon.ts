export type CouponStatus = 'UNUSED' | 'USED' | 'EXPIRED'

export interface Coupon {
  id: number
  /** 没领的是 null */
  userCouponId: number | null
  name: string
  text: string
  scopeText: string
  total: number
  claimed: number
  canClaim: boolean
  claimedByMe: number | boolean
  startAt: string
  endAt: string
  status: string
}
