import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import AdminLayout from '@/layout/AdminLayout.vue'
import { useUserStore } from '@/stores/user'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    /** 标题旁边的一句说明 */
    hint?: string
    /** 不登录也能看 */
    open?: boolean
  }
}

const pages: RouteRecordRaw[] = [
  {
    path: 'dashboard',
    component: () => import('@/views/dashboard/DashboardView.vue'),
    meta: { title: '今天的集', hint: '卖了多少，还有什么要处理' },
  },
  {
    path: 'products',
    component: () => import('@/views/products/ProductsView.vue'),
    meta: { title: '商品' },
  },
  {
    path: 'products/query',
    component: () => import('@/views/products/ProductQueryView.vue'),
    meta: { title: '主数据工作台', hint: '多条件检索、批量上下架、类目统计、主图上传、CSV 导出' },
  },
  {
    path: 'products/new',
    component: () => import('@/views/products/ProductEditor.vue'),
    meta: { title: '新增商品' },
  },
  {
    path: 'products/:id(\\d+)',
    component: () => import('@/views/products/ProductEditor.vue'),
    meta: { title: '编辑商品' },
  },
  {
    path: 'categories',
    component: () => import('@/views/categories/CategoriesView.vue'),
    meta: { title: '类目', hint: '只有两级，商品挂在第二级下面' },
  },
  {
    path: 'stocks',
    component: () => import('@/views/stocks/StocksView.vue'),
    meta: { title: '库存', hint: '每次变动都会记一笔流水' },
  },
  {
    path: 'promotions',
    component: () => import('@/views/promotions/PromotionsView.vue'),
    meta: { title: '活动', hint: '到时间自动生效，用户不用领' },
  },
  {
    path: 'coupons',
    component: () => import('@/views/coupons/CouponsView.vue'),
    meta: { title: '优惠券', hint: '用户领了才能用' },
  },
  {
    path: 'price-try',
    component: () => import('@/views/pricetry/PriceTryView.vue'),
    meta: { title: '优惠试算', hint: '不下单，先看看这几件要多少钱' },
  },
  {
    path: 'orders',
    component: () => import('@/views/orders/OrdersView.vue'),
    meta: { title: '订单' },
  },
  {
    path: 'orders/:id(\\d+)',
    component: () => import('@/views/orders/OrderView.vue'),
    meta: { title: '订单详情' },
  },
  {
    path: 'seckill',
    component: () => import('@/views/seckill/EventsView.vue'),
    meta: { title: '秒杀场次', hint: '建好就从普通库存里把货划出来' },
  },
  {
    path: 'seckill-board/:id(\\d+)?',
    component: () => import('@/views/seckill/BoardView.vue'),
    meta: { title: '秒杀看板', hint: '两份库存对不对得上，盯着这里' },
  },
  {
    path: 'search',
    component: () => import('@/views/search/SearchView.vue'),
    meta: { title: '搜索', hint: '改完词，在右边马上试' },
  },
  {
    path: 'versions',
    component: () => import('@/views/versions/VersionsView.vue'),
    meta: { title: '版本开关', hint: '同一个功能的三种做法，随时切换对比' },
  },
]

const router = createRouter({
  // 用 # 路由：打包后放在任何静态服务器上，刷新都不会 404
  history: createWebHashHistory(),
  routes: [
    {
      path: '/login',
      component: () => import('@/views/login/LoginView.vue'),
      meta: { title: '登录', open: true },
    },
    { path: '/', component: AdminLayout, redirect: '/dashboard', children: pages },
    { path: '/:rest(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.open) return true
  const userStore = useUserStore()
  try {
    if (await userStore.restore()) return true
    userStore.clear()
  } catch {
    // 凭证过期时请求封装已经清掉了。后端没启动也会走到这里，
    // 这时不清凭证：等后端起来刷新一下还能用，不用重新登录
  }
  return { path: '/login', query: to.path === '/dashboard' ? {} : { redirect: to.fullPath } }
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 万选管理端` : '万选管理端'
})

export default router
