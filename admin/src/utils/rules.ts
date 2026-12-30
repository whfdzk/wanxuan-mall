import type { CouponType, FullCutTier } from '@/api/types'
import { moneyShort, rateText } from './format'

// 把规则翻译成一句人话。配活动最怕“以为是这个意思”，写的时候就让人看到最后的意思

export function discountSentence(rate: number | null): string {
  if (!rate) return '还没有填打几折'
  return `每件打 ${rateText(rate)}，原价 100 元的卖 ${rate} 元`
}

/** 档位按门槛从低到高排好，填的时候可以乱着填 */
export function sortTiers(tiers: FullCutTier[]): FullCutTier[] {
  return [...tiers].sort((a, b) => a.full - b.full)
}

export function fullCutSentence(tiers: FullCutTier[]): string {
  const done = sortTiers(tiers.filter((tier) => tier.full > 0 && tier.cut > 0))
  if (done.length === 0) return '还没有填满多少减多少'
  const parts = done.map((tier) => `满 ${moneyShort(tier.full)} 元减 ${moneyShort(tier.cut)} 元`)
  return done.length === 1 ? parts[0] : `${parts.join('，')}；只按够得着的最高一档减一次`
}

/** 有问题返回一句话，没问题返回空串 */
export function checkTiers(tiers: FullCutTier[]): string {
  if (tiers.some((tier) => tier.full <= 0 || tier.cut <= 0)) return '每一档的金额都要填'
  const sorted = sortTiers(tiers)
  for (const [index, tier] of sorted.entries()) {
    const name = `满 ${moneyShort(tier.full)} 元这一档`
    if (tier.cut >= tier.full) return `${name}减得比门槛还多，等于白送`
    const previous = sorted[index - 1]
    if (previous && previous.full === tier.full) return `${name}写了两遍`
    if (previous && previous.cut >= tier.cut) return `${name}减得不比低一档多，没人会去凑`
  }
  return ''
}

export interface CouponRule {
  type: CouponType
  threshold: number | null
  cut: number | null
  rate: number | null
  maxCut: number | null
}

export function couponSentence(rule: CouponRule): string {
  const door = rule.threshold ? `满 ${moneyShort(rule.threshold)} 元` : '不限金额，'
  if (rule.type === 'CUT') return rule.cut ? `${door}减 ${moneyShort(rule.cut)} 元` : '还没有填减多少'
  if (!rule.rate) return '还没有填打几折'
  const cap = rule.maxCut ? `，最多减 ${moneyShort(rule.maxCut)} 元` : '，不封顶'
  return `${door}打 ${rateText(rule.rate)}${cap}`
}

export function checkCoupon(rule: CouponRule): string {
  if (rule.type === 'RATE') return rule.rate ? '' : '还没有填打几折'
  if (!rule.cut) return '还没有填减多少'
  if (rule.threshold && rule.cut >= rule.threshold) return '减得比门槛还多，等于白送'
  return ''
}
