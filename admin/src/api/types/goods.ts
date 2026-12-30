import type { OnOff } from './common'

// ---------------- 类目 ----------------

export interface Category {
  id: number
  name: string
  art: string
  sort: number
  productCount: number
  children?: Category[]
}

export interface CategorySave {
  parentId: number
  name: string
  art: string
  sort: number
}

// ---------------- 商品 ----------------

export interface Attr {
  name: string
  value: string
}

export interface ProductRow {
  id: number
  title: string
  brand: string
  categoryName: string
  art: string
  color: string
  minPrice: number
  skuCount: number
  stock: number
  sales: number
  status: OnOff
  updatedAt: string
}

export interface ProductSku {
  id: number
  /** 按规格名的顺序排，比如 ["酒红","M"]；没有规格的商品是空数组 */
  values: string[]
  price: number
  stock: number
  sold: number
  status: OnOff
}

export interface ProductDetail {
  id: number
  categoryId: number
  brand: string
  title: string
  subtitle: string
  attrs: Attr[]
  specNames: string[]
  skus: ProductSku[]
  status: OnOff
}

export interface ProductSave extends Omit<ProductDetail, 'id' | 'skus'> {
  skus: { id: number | null; values: string[]; price: number; stock: number; status: OnOff }[]
}

/** 用户端列表里的一格，搜索试搜用得到 */
export interface ProductCard {
  id: number
  skuId: number | null
  title: string
  brand: string
  art: string
  color: string
  price: number
  originPrice: number | null
  sales: number
  score: number
  tags: string[]
  specText: string | null
}

// ---------------- 库存 ----------------

export interface Stock {
  skuId: number
  productId: number
  title: string
  specText: string
  art: string
  color: string
  price: number
  stock: number
  sold: number
}

export interface StockLog {
  delta: number
  reason: string
  refNo: string
  createdAt: string
}

// ---------------- 搜索 ----------------

export interface Synonym {
  id: number
  /** 第一个是标准叫法 */
  words: string[]
}

export interface SearchIndex {
  docs: number
  terms: number
  buildMs: number
  fileSize: number
  builtAt: string | null
}

export interface SearchResult {
  version: number
  costMs: number
  total: number
  items: ProductCard[]
  facets: {
    categories: { id: number; name: string; count: number }[]
    brands: { name: string; count: number }[]
    colors: { name: string; count: number }[]
    prices: { min: number; max: number | null; label: string; count: number }[]
  }
  words: string[]
  expanded: { word: string; to: string[] }[]
}
