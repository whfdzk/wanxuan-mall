import { computed, ref } from 'vue'
import { createProduct, fetchProduct, updateProduct } from '@/api/products'
import type { Attr, OnOff, ProductSave } from '@/api/types'
import {
  buildRows,
  checkMatrix,
  countChange,
  MAX_ROWS,
  rowFrom,
  specsFrom,
  toSkus,
  type MatrixRow,
  type Spec,
} from './specMatrix'

export interface BaseInfo {
  categoryId: number | null
  brand: string
  title: string
  subtitle: string
  status: OnOff
}

/** 编辑页的全部数据和动作。页面上的几块（基本信息、规格、预览）都从这里拿 */
export function useProductDraft() {
  const id = ref<number | null>(null)
  const base = ref<BaseInfo>({ categoryId: null, brand: '', title: '', subtitle: '', status: 'ON' })
  const attrs = ref<Attr[]>([])
  const specs = ref<Spec[]>([])
  const rows = ref<MatrixRow[]>([])
  /** 见过的每一行，放在外面不让 Vue 监听，它只是个存档 */
  let known = new Map<string, MatrixRow>()

  const change = computed(() => countChange(rows.value, known))
  const problem = computed(() => {
    if (!base.value.title) return '还没有写商品名'
    if (!base.value.categoryId) return '还没有选类目'
    if (!base.value.brand) return '还没有写品牌'
    return checkMatrix(specs.value, rows.value)
  })

  function refresh() {
    rows.value = buildRows(specs.value, known)
    // ref 会把里面的对象包成响应式的，存档里要换成包过的这一份，
    // 不然在页面上填的价格和存档里的不是同一个对象
    for (const row of rows.value) known.set(row.key, row)
  }

  /** 改规格前先在旁边算一遍有多少行，太多就不让改 */
  function setSpecs(next: Spec[]): string {
    const total = next.reduce((product, spec) => product * Math.max(1, spec.values.length), 1)
    if (total > MAX_ROWS) return `这样会有 ${total} 种组合，最多 ${MAX_ROWS} 种`
    specs.value = next
    refresh()
    return ''
  }

  function reset() {
    id.value = null
    base.value = { categoryId: null, brand: '', title: '', subtitle: '', status: 'ON' }
    attrs.value = [{ name: '材质', value: '' }]
    specs.value = []
    known = new Map()
    refresh()
  }

  async function load(productId: number) {
    const detail = await fetchProduct(productId)
    id.value = detail.id
    const { categoryId, brand, title, subtitle, status } = detail
    base.value = { categoryId, brand, title, subtitle, status }
    attrs.value = detail.attrs.map((attr) => ({ ...attr }))
    specs.value = specsFrom(detail.specNames, detail.skus)
    known = new Map(detail.skus.map((sku) => [rowFrom(sku).key, rowFrom(sku)]))
    // 没有规格的商品，后端可能给 [] 也可能给 ["默认"]，统一成一个空组合，矩阵才对得上
    if (detail.specNames.length === 0 && detail.skus.length > 0) {
      known = new Map([['', { ...rowFrom(detail.skus[0]), key: '', values: [] }]])
    }
    refresh()
    // 老商品本来就缺的组合（比如没有黑色 XL）默认关着，不然一保存就凭空多出来
    for (const row of rows.value) if (row.id === null) row.enabled = false
  }

  async function save() {
    if (!base.value.categoryId) return
    const data: ProductSave = {
      ...base.value,
      categoryId: base.value.categoryId,
      attrs: attrs.value.filter((attr) => attr.name && attr.value),
      specNames: specs.value.map((spec) => spec.name),
      skus: toSkus(rows.value),
    }
    await (id.value === null ? createProduct(data) : updateProduct(id.value, data))
  }

  return { id, base, attrs, specs, rows, change, problem, setSpecs, reset, load, save }
}
