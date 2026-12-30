export interface Page<T> {
  total: number
  items: T[]
}

export interface PageQuery {
  page: number
  size: number
}

/** 上架或生效是 ON，下架或停用是 OFF */
export type OnOff = 'ON' | 'OFF'

// ---------------- 登录 ----------------

export interface User {
  id: number
  phone: string
  nickname: string
  role: 'USER' | 'ADMIN'
}

export interface LoginResult {
  token: string
  user: User
}

// ---------------- 首页看板 ----------------

export interface Dashboard {
  cards: {
    todayOrders: number
    todayAmount: number
    unpaid: number
    toShip: number
    refundToday: number
    lowStock: number
  }
  hours: { hour: number | string; orders: number; amount: number }[]
  days: { date: string; orders: number; amount: number }[]
  categories: { name: string; amount: number }[]
  top: { productId: number; title: string; art: string; color: string; sold: number; amount: number }[]
}

// ---------------- 版本开关 ----------------

export type ModuleKey = 'seckill' | 'search' | 'spec' | 'price' | 'order'
export type VersionNo = 1 | 2 | 3

export interface ModuleVersion {
  module: ModuleKey
  name: string
  version: VersionNo
  titles: string[]
}
