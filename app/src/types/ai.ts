import type { ProductCard } from './product'

export type AiMode = 'demo' | 'real'

/** AI 从一句话里听出来的条件，听不出来的是 null */
export interface GuideIntent {
  keyword: string | null
  category: string | null
  color: string | null
  priceMin: number | null
  priceMax: number | null
  sort: string | null
  scene: string | null
}

export interface GuideProduct extends ProductCard {
  stock: number
  reason: string
}

export interface GuideAnswer {
  mode: AiMode
  intent: GuideIntent
  reply: string
  products: GuideProduct[]
}

export interface ReviewPoint {
  point: string
  count: number
  quote: string
}

export interface ReviewSummary {
  mode: AiMode
  total: number
  summary: string
  good: ReviewPoint[]
  bad: ReviewPoint[]
}
