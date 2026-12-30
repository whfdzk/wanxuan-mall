import type { ProductCard } from './product'

export type SortKey = 'default' | 'sales' | 'priceAsc' | 'priceDesc'

/** 用户选的筛选条件 */
export interface SearchFilter {
  categoryId: number | null
  brands: string[]
  colors: string[]
  priceMin: number | null
  priceMax: number | null
}

export interface NameCount {
  name: string
  count: number
}

export interface CategoryCount extends NameCount {
  id: number
}

export interface PriceRange {
  min: number
  /** null 表示没有上限 */
  max: number | null
  label: string
  count: number
}

/** 每个筛选条件各有多少件。只有第三版搜索会给，前两版是空数组 */
export interface Facets {
  categories: CategoryCount[]
  brands: NameCount[]
  colors: NameCount[]
  prices: PriceRange[]
}

export interface SearchResult {
  version: number
  costMs: number
  total: number
  items: ProductCard[]
  facets: Facets
  /** 搜索词被拆成了哪些词 */
  words: string[]
  /** 哪个词顺带找了哪些近义词 */
  expanded: { word: string; to: string[] }[]
  /** 没有一件对得上所有的词，给的是最接近的 */
  relaxed: boolean
}
