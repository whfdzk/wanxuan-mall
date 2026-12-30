import type { ProductDetail, Sku, Spec } from '@/types/product'

// 规格选择的规则都在这里。picked 是每一行选了什么，没选的是空字符串，
// 比如 specs 是 [颜色, 尺码]，选了酒红、还没选尺码，picked 就是 ['酒红', '']。

/**
 * 第 row 行的 value 现在能不能选。
 *
 * 规则是“从上往下挑”：只看它上面几行已经选了什么。
 * 这样颜色永远可以换，换了颜色以后，没货的尺码才变灰。
 * 要是反过来也限制，选了 M 码，没有 M 码的颜色就全点不动了，用户会卡住。
 */
export function canPick(skus: Sku[], picked: string[], row: number, value: string): boolean {
  return skus.some(
    (sku) => sku.stock > 0 && sku.values[row] === value && picked.slice(0, row).every((v, i) => !v || sku.values[i] === v),
  )
}

/** 选中（再点一次取消）某个值，返回新的选择。换了上面的，下面配不上的要清掉 */
export function pickValue(skus: Sku[], picked: string[], row: number, value: string): string[] {
  const next = [...picked]
  next[row] = picked[row] === value ? '' : value
  for (let i = row + 1; i < next.length; i++) {
    if (next[i] && !canPick(skus, next, i, next[i])) next[i] = ''
  }
  return next
}

/** 每一行都选好了，才能确定是哪个规格 */
export function findSku(skus: Sku[], specs: Spec[], picked: string[]): Sku | null {
  if (!specs.length) return skus[0] ?? null
  if (picked.some((v) => !v)) return null
  return skus.find((sku) => sku.values.every((v, i) => v === picked[i])) ?? null
}

/** 刚打开时选什么：链接里指定了规格就用它，否则只替用户选好第一个有货的颜色 */
export function initialPick(product: ProductDetail, skuId: number | null): string[] {
  const target = product.skus.find((s) => s.id === skuId)
  if (target) return [...target.values]
  const firstInStock = product.skus.find((s) => s.stock > 0) ?? product.skus[0]
  return product.specs.map((spec, i) => (i === 0 || spec.values.length === 1 ? (firstInStock?.values[i] ?? '') : ''))
}

/** 最低价到最高价，一样就只写一个 */
export function priceRange(skus: Sku[]): { min: number; max: number } {
  const prices = skus.map((s) => s.finalPrice)
  return { min: Math.min(...prices), max: Math.max(...prices) }
}
