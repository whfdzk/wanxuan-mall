export interface MenuPage {
  path: string
  text: string
}

export interface MenuSection {
  text: string
  /** 只有一页的，点了直接进；有几页的，下面会多一排小标签 */
  pages: MenuPage[]
}

export const SECTIONS: MenuSection[] = [
  { text: '首页', pages: [{ path: '/dashboard', text: '首页' }] },
  {
    text: '商品',
    pages: [
      { path: '/products', text: '商品' },
      { path: '/products/query', text: '主数据工作台' },
      { path: '/categories', text: '类目' },
      { path: '/stocks', text: '库存' },
    ],
  },
  {
    text: '优惠',
    pages: [
      { path: '/promotions', text: '活动' },
      { path: '/coupons', text: '优惠券' },
      { path: '/price-try', text: '试算' },
    ],
  },
  { text: '订单', pages: [{ path: '/orders', text: '订单' }] },
  {
    text: '秒杀',
    pages: [
      { path: '/seckill', text: '场次' },
      { path: '/seckill-board', text: '看板' },
    ],
  },
  { text: '搜索', pages: [{ path: '/search', text: '搜索' }] },
  { text: '版本', pages: [{ path: '/versions', text: '版本' }] },
]

/** /products/12 也算在 /products 里 */
export function isUnder(current: string, path: string): boolean {
  return current === path || current.startsWith(`${path}/`)
}
