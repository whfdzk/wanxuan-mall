import { del, get, post } from './request'
import type { ReconcileResult, SeckillBoard, SeckillEvent, SeckillSave } from './types'

export const fetchEvents = () => get<SeckillEvent[]>('/admin/seckill/events', {}, { silent: true })

export const createEvent = (data: SeckillSave) => post('/admin/seckill/events', data)

export const deleteEvent = (id: number) => del(`/admin/seckill/events/${id}`)

export const fetchBoard = (itemId: number) =>
  get<SeckillBoard>(`/admin/seckill/items/${itemId}/board`, {}, { silent: true })

export const reconcile = (itemId: number) => post<ReconcileResult>(`/admin/seckill/items/${itemId}/reconcile`)
