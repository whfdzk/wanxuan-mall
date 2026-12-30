import type { OnOff, OrderStatus, OrderType, ScopeType } from '@/api/types'
import { timeState } from './date'

/** 状态签的四种样子：要处理、正常、提醒、已经结束 */
export type Tone = 'todo' | 'good' | 'warn' | 'mute'

export interface StatusText {
  text: string
  tone: Tone
}

export const ORDER_STATUS: Record<OrderStatus, StatusText> = {
  UNPAID: { text: '待付款', tone: 'warn' },
  PAID: { text: '待发货', tone: 'todo' },
  SHIPPED: { text: '待收货', tone: 'good' },
  DONE: { text: '已完成', tone: 'mute' },
  CLOSED: { text: '已关闭', tone: 'mute' },
  REFUNDED: { text: '已全部退款', tone: 'mute' },
}

export const ORDER_TYPE: Record<OrderType, string> = { NORMAL: '普通', SECKILL: '秒杀' }

export const PRODUCT_STATUS: Record<OnOff, StatusText> = {
  ON: { text: '在售', tone: 'good' },
  OFF: { text: '已下架', tone: 'mute' },
}

export const SCOPE_TYPE: Record<ScopeType, string> = {
  ALL: '全场',
  CATEGORY: '指定类目',
  PRODUCT: '指定商品',
}

/** 活动和券：停用优先，其次看时间到没到 */
export function campaignStatus(item: { status: OnOff; startAt: string; endAt: string }): StatusText {
  if (item.status === 'OFF') return { text: '已停用', tone: 'mute' }
  const state = timeState(item.startAt, item.endAt)
  if (state === 'COMING') return { text: '还没开始', tone: 'warn' }
  return state === 'RUNNING' ? { text: '进行中', tone: 'todo' } : { text: '已结束', tone: 'mute' }
}
