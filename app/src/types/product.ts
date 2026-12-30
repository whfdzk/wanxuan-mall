import type { Coupon } from './coupon'
import type { SeckillEvent } from './seckill'

/** 分页返回的统一样子 */
export interface PageResult<T> {
  total: number
  items: T[]
}

/** 列表里的一格商品。金额都是分 */
export interface ProductCard {
  id: number
  /** 平时是 null；后端把每种规格当成单独商品时才有值，跳详情要带上 */
  skuId: number | null
  title: string
  brand: string
  /** 画什么，见 components/art */
  art: string
  color: string
  price: number
  originPrice: number | null
  sales: number
  score: number
  tags: string[]
  specText: string | null
}

export interface Category {
  id: number
  name: string
  art: string
  children?: Category[]
}

export interface HomeData {
  categories: Category[]
  seckill: SeckillEvent | null
  hot: ProductCard[]
}

export interface Sku {
  id: number
  specText: string
  /** 和 specs 的顺序一一对应，比如 ["酒红","M"] */
  values: string[]
  color: string
  price: number
  /** 单品打折后的价 */
  finalPrice: number
  stock: number
}

export interface Spec {
  name: string
  values: string[]
}

export interface ProductDetail {
  id: number
  title: string
  subtitle: string
  brand: string
  categoryId: number
  categoryName: string
  art: string
  sales: number
  score: number
  reviewCount: number
  attrs: { name: string; value: string }[]
  specs: Spec[]
  skus: Sku[]
  promotions: { id: number; name: string; text: string }[]
  coupons: Coupon[]
}

export type ReviewLevel = 'all' | 'good' | 'bad'

export interface Review {
  id: number
  nickname: string
  score: number
  content: string
  specText: string
  createdAt: string
}

export interface ReviewPage extends PageResult<Review> {
  good: number
  bad: number
  avg: number
}
