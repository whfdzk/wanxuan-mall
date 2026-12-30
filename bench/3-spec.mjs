// 实测三：规格和价格。改了价格、标题、删掉规格以后，老订单变不变；改一次标题要动几行
import { ALL_V3, call, get, must, newId, post, run, settings, table } from './lib.mjs'

run(async () => {
  const admin = (await must(post('/api/auth/login', { phone: '13900000001', password: 'admin123' }), '登录')).token
  const user = (await must(post('/api/auth/login', { phone: '13800000002', password: '123456' }), '登录')).token
  const address = (await must(get('/api/addresses', user), '地址'))[0].id
  const rows = []
  for (const v of [1, 2, 3]) {
    await settings({ versions: { ...ALL_V3, spec: v } })
    // 新建一件 5 种颜色 × 6 个码的衣服
    const colors = ['红色', '黑色', '白色', '蓝色', '绿色'], sizes = ['S', 'M', 'L', 'XL', 'XXL', 'XXXL']
    const base = { categoryId: 11, brand: '实测', title: `实测规格衣服${newId()}`, subtitle: '', attrs: [], specNames: ['颜色', '尺码'],
      skus: colors.flatMap((c) => sizes.map((s) => ({ values: [c, s], price: 10000, stock: 50 }))) }
    const id = await must(post('/api/admin/products', base, admin), '新建')
    const found = await must(get(`/api/search?q=${base.title}&size=100`), '搜索')
    const shown = found.items.filter((i) => i.id === id).length
    const sku = (await must(get(`/api/admin/products/${id}`, admin), '看规格')).skus[0]
    const order = await must(post('/api/orders', { requestId: newId(), items: [{ skuId: sku.id, quantity: 1 }], addressId: address }, user), '下单')
    const before = (await must(get(`/api/orders/${order.orderId}`, user), '订单')).items[0]
    // 涨价、改名，再把买的那个规格删掉
    await must(call('PUT', `/api/admin/products/${id}`, { ...base, title: '改过的名字', skus: base.skus.slice(1).map((s) => ({ ...s, price: 15000 })) }, admin), '改商品')
    await must(call('PUT', `/api/admin/products/${id}`, { ...base, title: '改过的名字', skus: base.skus.map((s) => ({ ...s, price: 15000 })) }, admin), '再改一次')
    const after = (await must(get(`/api/orders/${order.orderId}`, user), '订单')).items[0]
    rows.push([`第${'一二三'[v - 1]}版`, shown, v === 1 ? 30 : 1, before.price === after.price ? '没变' : `100 元变成 ${after.price / 100} 元`,
      before.title === after.title ? '没变' : '跟着变了'])
    await post(`/api/orders/${order.orderId}/cancel`, {}, user)
    await must(call('PUT', `/api/admin/products/${id}/status`, { status: 'OFF' }, admin), '下架')
  }
  table('规格和价格：一件 5 色 × 6 码的衣服，下单后店主涨价 50 元、改名',
    ['版本', '搜出来占几格', '改一次名字要改几处', '老订单的单价', '老订单的商品名'], rows)
})
