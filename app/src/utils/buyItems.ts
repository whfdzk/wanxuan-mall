import type { BuyItem } from '@/types/cart'

// 去结算时，要买的东西写在地址里：items=12x2,15x1 表示规格 12 买 2 件、规格 15 买 1 件。
// 放地址里而不是内存里，结算页按刷新也不会丢。

export function packItems(items: BuyItem[]): string {
  return items.map((i) => `${i.skuId}x${i.quantity}`).join(',')
}

export function unpackItems(text: string): BuyItem[] {
  return text
    .split(',')
    .map((part) => part.split('x').map(Number))
    .filter(([skuId, quantity]) => skuId > 0 && quantity > 0)
    .map(([skuId, quantity]) => ({ skuId, quantity }))
}
