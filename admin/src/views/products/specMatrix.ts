import type { ProductSku, ProductSave } from '@/api/types'

/** 一种规格和它的几个值，比如 颜色：酒红、黑色 */
export interface Spec {
  name: string
  values: string[]
}

/** 矩阵里的一行，就是一个真正能买的规格 */
export interface MatrixRow {
  key: string
  values: string[]
  /** 数据库里已经有的规格才有 id，这种行的库存不能在这里改 */
  id: number | null
  price: number | null
  stock: number | null
  sold: number
  /** 打开页面时的价格，用来数一共改了几个价 */
  oldPrice: number | null
  /** 打开页面时是不是在卖 */
  wasOn: boolean
  /** 这个组合卖不卖。比如“黑色只有 M 码”，就把黑色其他码关掉 */
  enabled: boolean
}

export const MAX_SPECS = 3
export const MAX_ROWS = 200

export const keyOf = (values: string[]) => values.join('/')

/**
 * 把每种规格的值两两组合起来：
 * [[红,黑],[S,M]] → [红,S] [红,M] [黑,S] [黑,M]
 * 做法是从一个空组合开始，每来一种规格，就让手里的每个组合分别接上它的每个值。
 * 一种规格都没有时，结果是一个空组合，正好对应“没有规格的商品只有一行”。
 */
export function combine(lists: string[][]): string[][] {
  return lists.reduce<string[][]>((done, list) => done.flatMap((prefix) => list.map((value) => [...prefix, value])), [
    [],
  ])
}

/** 后端给的是一行行规格，倒推出每种规格有哪些值，顺序按出现的先后 */
export function specsFrom(names: string[], skus: ProductSku[]): Spec[] {
  const selling = skus.filter((sku) => sku.status === 'ON')
  // 全下架了也要能看到原来有什么
  const source = selling.length > 0 ? selling : skus
  return names.map((name, index) => ({ name, values: [...new Set(source.map((sku) => sku.values[index]))] }))
}

export function rowFrom(sku: ProductSku): MatrixRow {
  return {
    key: keyOf(sku.values),
    values: sku.values,
    id: sku.id,
    price: sku.price,
    stock: sku.stock,
    sold: sku.sold,
    oldPrice: sku.price,
    wasOn: sku.status === 'ON',
    enabled: sku.status === 'ON',
  }
}

/**
 * 按最新的规格重新排出所有行。
 * known 里存着见过的每一行：删掉一个值又加回来，之前填的价格还在，不用重填。
 */
export function buildRows(specs: Spec[], known: Map<string, MatrixRow>): MatrixRow[] {
  return combine(specs.map((spec) => spec.values)).map((values) => {
    const key = keyOf(values)
    let row = known.get(key)
    if (!row) {
      row = { key, values, id: null, price: null, stock: null, sold: 0, oldPrice: null, wasOn: false, enabled: true }
      known.set(key, row)
    }
    return row
  })
}

export interface MatrixChange {
  added: number
  removed: number
  repriced: number
}

/** 保存前告诉人：这一下会加几个、下架几个、改几个价 */
export function countChange(rows: MatrixRow[], known: Map<string, MatrixRow>): MatrixChange {
  const selling = new Set(rows.filter((row) => row.enabled).map((row) => row.key))
  let removed = 0
  for (const row of known.values()) if (row.wasOn && !selling.has(row.key)) removed++
  const enabled = rows.filter((row) => row.enabled)
  return {
    added: enabled.filter((row) => !row.wasOn).length,
    removed,
    repriced: enabled.filter((row) => row.wasOn && row.price !== row.oldPrice).length,
  }
}

/** 有问题返回一句话，没问题返回空串 */
export function checkMatrix(specs: Spec[], rows: MatrixRow[]): string {
  for (const spec of specs) {
    if (!spec.name) return '有一种规格还没有起名字'
    if (spec.values.length === 0) return `“${spec.name}”还没有加值`
  }
  if (new Set(specs.map((spec) => spec.name)).size < specs.length) return '规格名重复了'
  const selling = rows.filter((row) => row.enabled)
  if (selling.length === 0) return '至少要有一个在卖的规格'
  const bad = selling.find((row) => row.price === null || row.price <= 0 || row.stock === null)
  if (!bad) return ''
  const name = bad.values.length > 0 ? `“${bad.key}”` : ''
  return bad.stock === null && bad.price ? `${name}还没有填库存` : `${name}还没有填价格`
}

/** 关掉的组合不传给后端，后端会把没传的已有规格下架 */
export function toSkus(rows: MatrixRow[]): ProductSave['skus'] {
  return rows
    .filter((row) => row.enabled)
    .map((row) => ({ id: row.id, values: row.values, price: row.price ?? 0, stock: row.stock ?? 0, status: 'ON' }))
}
