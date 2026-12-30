import { get, post, put } from './request'
import type { OnOff, Page, PageQuery, ProductDetail, ProductRow, ProductSave } from './types'

export interface ProductQuery {
  keyword?: string
  categoryId?: number | null
  status?: OnOff | ''
}

export const fetchProducts = (query: ProductQuery & PageQuery) =>
  get<Page<ProductRow>>('/admin/products', query, { silent: true })

export const fetchProduct = (id: number) => get<ProductDetail>(`/admin/products/${id}`, {}, { silent: true })

export const createProduct = (data: ProductSave) => post('/admin/products', data)

export const updateProduct = (id: number, data: ProductSave) => put(`/admin/products/${id}`, data)

export const setProductStatus = (id: number, status: OnOff) => put(`/admin/products/${id}/status`, { status })

// ---------------- 主数据工作台（多条件检索、批量改状态、类目统计、图片上传、CSV 导出） ----------------

/** 多条件检索的入参，价格单位是分 */
export interface HitQuery {
  keyword?: string
  brand?: string
  categoryId?: number | null
  status?: OnOff | ''
  minPrice?: number | null
  maxPrice?: number | null
  sortBy?: '' | 'price' | 'sales' | 'stock'
}

export interface ProductHit {
  id: number
  title: string
  brand: string
  categoryId: number
  minPrice: number
  sales: number
  status: OnOff
  skuCount: number
  stock: number
}

export interface CategoryStat {
  categoryId: number
  categoryName: string
  productCount: number
  sales: number
  minPrice: number
}

/** 走 MyBatis 的 XML 动态 SQL，条件为空的不往后端传 */
export const queryProducts = (query: HitQuery & PageQuery) =>
  get<Page<ProductHit>>('/admin/products/query', query, { silent: true })

export const batchSetStatus = (ids: number[], status: OnOff) =>
  put<number>('/admin/products/batch-status', { ids, status })

export const fetchCategoryStats = (status: OnOff = 'ON') =>
  get<CategoryStat[]>('/admin/products/stats/category', { status }, { silent: true })

export const uploadProductImage = (id: number, file: File) => {
  const form = new FormData()
  form.append('file', file)
  return post<{ url: string; name: string; size: number }>(`/admin/files/products/${id}/image`, form)
}
