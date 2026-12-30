import { get } from './request'
import type { HomeData, ProductDetail, ReviewLevel, ReviewPage } from '@/types/product'
import type { SearchFilter, SearchResult, SortKey } from '@/types/search'

export const fetchHome = () => get<HomeData>('/home')

export const search = (q: string, filter: SearchFilter, sort: SortKey, page: number, size = 20) =>
  get<SearchResult>('/search', {
    ...filter,
    q,
    // 多选的条件用逗号连起来传
    brands: filter.brands.join(','),
    colors: filter.colors.join(','),
    sort,
    page,
    size,
  })

export const fetchSuggest = (q: string) => get<string[]>('/search/suggest', { q })

export const fetchProduct = (id: number, skuId?: number | null) => get<ProductDetail>(`/products/${id}`, { skuId })

export const fetchReviews = (id: number, level: ReviewLevel, page: number, size = 10) =>
  get<ReviewPage>(`/products/${id}/reviews`, { level, page, size })
