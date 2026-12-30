import { get, post } from './request'
import type { BuyResult, SeckillPageData } from '@/types/seckill'

export const fetchSeckill = () => get<SeckillPageData>('/seckill')

export const buySeckill = (itemId: number, requestId: string, addressId: number) =>
  post<BuyResult>(`/seckill/items/${itemId}/buy`, { requestId, addressId })

export const fetchSeckillResult = (token: string) => get<BuyResult>(`/seckill/result/${token}`)
