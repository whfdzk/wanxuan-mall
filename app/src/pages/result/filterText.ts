import type { Facets, SearchFilter } from '@/types/search'
import { yuan } from '@/utils/money'

export function emptyFilter(): SearchFilter {
  return { categoryId: null, brands: [], colors: [], priceMin: null, priceMax: null }
}

/** 一个已经选上的条件，remove 是“去掉它要怎么改” */
export interface ActiveFilter {
  key: string
  name: string
  remove: Partial<SearchFilter>
}

function priceName(min: number | null, max: number | null): string {
  if (!min) return `${yuan(max)} 元以下`
  if (max === null) return `${yuan(min)} 元以上`
  return `${yuan(min)}–${yuan(max)} 元`
}

/** 把选上的条件摊平成一排小标签，方便单个去掉 */
export function activeFilters(f: SearchFilter, facets: Facets | null, categoryName: string): ActiveFilter[] {
  const list: ActiveFilter[] = []
  if (f.categoryId !== null) {
    const name = facets?.categories.find((c) => c.id === f.categoryId)?.name || categoryName || '已选类目'
    list.push({ key: 'category', name, remove: { categoryId: null } })
  }
  for (const b of f.brands) list.push({ key: `b-${b}`, name: b, remove: { brands: f.brands.filter((x) => x !== b) } })
  for (const c of f.colors) list.push({ key: `c-${c}`, name: c, remove: { colors: f.colors.filter((x) => x !== c) } })
  if (f.priceMin !== null || f.priceMax !== null) {
    list.push({ key: 'price', name: priceName(f.priceMin, f.priceMax), remove: { priceMin: null, priceMax: null } })
  }
  return list
}
