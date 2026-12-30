// 主线走一遍：搜索 → 选规格 → 加购 → 用券结算 → 付款 → 部分退款 → 秒杀下单 → 关单还库存，再加管理端和 AI。
// 用法：node bench/flow.mjs（不需要打开实测开关，用的是演示账号；改过的都会改回去）
import { API_BASE, call, get, must, newId, pay, post, sleep } from './lib.mjs'

let step = 0
const done = (text) => console.log(`${String(++step).padStart(2)}. 通过  ${text}`)
const check = (ok, text) => { if (!ok) throw new Error(`第 ${step + 1} 步不对：${text}`) }
const yuan = (cent) => `${(cent / 100).toFixed(2)} 元`
const login = async (phone, password) => (await must(post('/api/auth/login', { phone, password }), `登录 ${phone}`)).token
const refused = async (promise, text) => { const r = await promise; check(r.code !== 0, text); return r.msg }

try {
  console.log(`后端 ${API_BASE}\n`)
  const user = await login('13800000003', '123456'), admin = await login('13900000001', 'admin123')
  const put = (path, body) => call('PUT', path, body, admin)
  const skuStock = async (productId, skuId) => (await must(get(`/api/admin/products/${productId}`, admin), '看库存')).skus.find((s) => s.id === skuId).stock
  const address = (await must(get('/api/addresses', user), '地址'))[0].id
  done('登录，有收货地址')

  // ---- 搜索 ----
  const found = await must(get('/api/search?q=红色连衣裙&size=20'), '搜索')
  check(found.total > 0 && found.facets.colors.length > 0, '应该搜得到，也应该有筛选项')
  const filtered = await must(get(`/api/search?q=红色连衣裙&brands=${found.facets.brands[0].name}&priceMax=30000&sort=priceAsc`), '筛选')
  check(filtered.total === 0 || filtered.items.every((i) => i.brand === found.facets.brands[0].name), '筛选后品牌不对')
  check(filtered.items.every((x, i, a) => i === 0 || a[i - 1].price <= x.price), '没有按价格从低到高')
  done(`搜“红色连衣裙”：${found.total} 件，后端 ${found.costMs} 毫秒，拆成 ${found.words.join('、')}；按品牌和价格筛剩 ${filtered.total} 件`)

  // ---- 选规格、加购 ----
  let product, sku
  for (const item of found.items) {
    product = await must(get(`/api/products/${item.id}`), '详情')
    sku = product.skus.find((s) => s.stock >= 5 && s.finalPrice * 3 >= 20000)
    if (sku) break
  }
  check(sku, '前 20 件里没有够货的')
  const other = (await must(get('/api/search?q=耳机&sort=sales'), '搜耳机')).items[0]
  const otherSku = (await must(get(`/api/products/${other.id}`), '详情')).skus.find((s) => s.stock >= 2)
  await must(call('DELETE', `/api/cart?ids=${(await must(get('/api/cart', user), '购物车')).map((c) => c.id).join(',') || 0}`, undefined, user), '清空购物车')
  await must(post('/api/cart', { skuId: sku.id, quantity: 2 }, user), '加购')
  await must(post('/api/cart', { skuId: sku.id, quantity: 1 }, user), '再加一件')
  await must(post('/api/cart', { skuId: otherSku.id, quantity: 1 }, user), '加购')
  const cart = await must(get('/api/cart', user), '购物车')
  check(cart.length === 2 && cart.find((c) => c.skuId === sku.id).quantity === 3, '同一种规格应该合成一行')
  done(`选规格加购：${product.title}（${sku.specText}）3 件，${other.title} 1 件`)

  // ---- 领券、算价 ----
  const canClaim = (await must(get('/api/coupons', user), '能领的券')).filter((c) => c.canClaim)
  for (const c of canClaim) await post(`/api/coupons/${c.id}/claim`, {}, user)
  const items = cart.map((c) => ({ skuId: c.skuId, quantity: c.quantity }))
  let bill = await must(post('/api/price/preview', { items, autoCoupon: true }, user), '算价')
  if (!bill.userCouponId) {
    // 这个脚本跑过很多遍，演示账号的券会用光。让管理员现发一张，领到就停掉
    const now = Date.now()
    const time = (ms) => new Date(ms + 8 * 36e5).toISOString().slice(0, 19).replace('T', ' ')
    const id = await must(post('/api/admin/coupons', { name: '主线脚本用', type: 'CUT', threshold: 10000, cut: 1000, rate: 100, maxCut: 0, scopeType: 'ALL', scopeIds: [], total: 1, perUser: 1, startAt: time(now - 36e5), endAt: time(now + 36e5) }, admin), '发券')
    await must(post(`/api/coupons/${id}/claim`, {}, user), '领券')
    await must(put(`/api/admin/coupons/${id}/status`, { status: 'OFF' }), '停券')
    bill = await must(post('/api/price/preview', { items, autoCoupon: true }, user), '算价')
  }
  check(bill.lines.reduce((a, l) => a + l.pay, 0) === bill.pay, '每行加起来应该等于应付')
  check(bill.steps.reduce((a, s) => a + s.amount, 0) === bill.discount, '每笔优惠加起来应该等于一共优惠')
  check(bill.userCouponId, '应该自动挑到一张能用的券')
  done(`算价：原价 ${yuan(bill.origin)}，${bill.steps.map((s) => `${s.rule} -${yuan(s.amount)}`).join('，')}，应付 ${yuan(bill.pay)}`)

  // ---- 下单、付款 ----
  const before = await skuStock(product.id, sku.id)
  const order = { requestId: newId(), items, userCouponId: bill.userCouponId, addressId: address, fromCart: true, payAmount: bill.pay }
  await refused(post('/api/orders', { ...order, requestId: newId(), payAmount: bill.pay - 100 }, user), '页面上的价和后端算的不一样，不该让下单')
  const made = await must(post('/api/orders', order, user), '下单')
  check((await must(post('/api/orders', order, user), '重复提交')).orderId === made.orderId, '同一个 requestId 应该还是那一单')
  check(before - await skuStock(product.id, sku.id) === 3, '库存应该少 3 件')
  check((await must(get('/api/cart', user), '购物车')).length === 0, '下单后购物车应该空了')
  check((await pay(user, made.orderId)).success, '付款')
  done('用券下单并付款：库存扣了 3 件，连点两次只有一单，价格被改过就不让下')

  // ---- 部分退款 ----
  let detail = await must(get(`/api/orders/${made.orderId}`, user), '订单')
  const line = detail.items.find((i) => i.skuId === sku.id)
  const back = []
  for (let i = 0; i < 3; i++) back.push((await must(post(`/api/orders/${made.orderId}/refund`, { items: [{ orderItemId: line.id, quantity: 1 }] }, user), '退一件')).amount)
  check(back.reduce((a, b) => a + b, 0) === line.payAmount, `三件退的钱加起来应该是 ${line.payAmount}，实际 ${back}`)
  await refused(post(`/api/orders/${made.orderId}/refund`, { items: [{ orderItemId: line.id, quantity: 1 }] }, user), '退完了不该还能退')
  detail = await must(get(`/api/orders/${made.orderId}`, user), '订单')
  check(detail.status === 'PAID' && detail.refunded === line.payAmount, `还有一件没退，应该还是待发货：${detail.status}`)
  check(await skuStock(product.id, sku.id) === before, '没发货就退，库存应该还回来')
  done(`部分退款：3 件一件一件退，${back.map(yuan).join('、')}，加起来正好是这一行付的 ${yuan(line.payAmount)}`)

  // ---- 发货、收货 ----
  await must(post(`/api/admin/orders/${made.orderId}/ship`, {}, admin), '发货')
  await refused(post(`/api/admin/orders/${made.orderId}/ship`, {}, admin), '不该能发两次货')
  await must(post(`/api/orders/${made.orderId}/confirm`, {}, user), '收货')
  detail = await must(get(`/api/orders/${made.orderId}`, user), '订单')
  check(detail.status === 'DONE', detail.status)
  done(`发货、收货：${detail.logs.map((l) => l.note).join(' → ')}`)

  // ---- 取消还库存还券 ----
  const cancel = await must(post('/api/orders', { requestId: newId(), items: [{ skuId: sku.id, quantity: 2 }], addressId: address }, user), '下单')
  await must(post(`/api/orders/${cancel.orderId}/cancel`, {}, user), '取消')
  check(await skuStock(product.id, sku.id) === before, '取消后库存应该还回来')
  check(!(await pay(user, cancel.orderId)).success, '取消的单不该能付款')
  done('取消没付款的单：库存还回来，不能再付款')

  // ---- 秒杀 ----
  const { events } = await must(get('/api/seckill', user), '秒杀')
  const event = events.find((e) => e.state === 'RUNNING')
  const target = event.items.find((i) => i.left > 1 && i.mine === 'NONE')
  let r = await must(post(`/api/seckill/items/${target.id}/buy`, { requestId: newId(), addressId: address }, user), '秒杀')
  let asked = 0
  while (r.state === 'QUEUING') { asked++; await sleep(100); r = await must(get(`/api/seckill/result/${r.token}`, user), '问结果') }
  check(r.state === 'DONE', r.message)
  const again = await must(post(`/api/seckill/items/${target.id}/buy`, { requestId: newId(), addressId: address }, user), '再抢一次')
  check(again.state === 'FAILED', '每人限一件')
  const coming = events.find((e) => e.state === 'COMING')
  if (coming) await refused(post(`/api/seckill/items/${coming.items[0].id}/buy`, { requestId: newId(), addressId: address }, user), '没开始的不该能抢')
  await must(post(`/api/orders/${r.orderId}/cancel`, {}, user), '取消秒杀单')
  const board = await must(get(`/api/admin/seckill/items/${target.id}/board`, admin), '看板')
  check(board.check.ok && board.dbStock === board.redisStock, JSON.stringify(board.check))
  done(`秒杀：${target.title} ${yuan(target.price)}，排队问了 ${asked} 次就抢到；再抢被拦；取消后两边都是 ${board.dbStock} 件`)

  // ---- 改价不影响老订单 ----
  const p = await must(get(`/api/admin/products/${product.id}`, admin), '商品')
  const save = (delta) => put(`/api/admin/products/${product.id}`, { ...p, skus: p.skus.filter((s) => s.status === 'ON').map((s) => ({ values: s.values, price: s.price + delta, stock: s.stock })) })
  await must(save(5000), '改价')
  check((await must(get(`/api/orders/${made.orderId}`, user), '订单')).items.find((i) => i.skuId === sku.id).price === line.price, '老订单的价格不该变')
  check((await must(get(`/api/products/${product.id}`), '详情')).skus.find((s) => s.id === sku.id).price === line.price + 5000, '新价格应该马上看得到')
  await must(save(0), '改回来')
  await must(put(`/api/admin/products/${product.id}/status`, { status: 'OFF' }), '下架')
  await sleep(300)
  check(!(await must(get(`/api/search?q=${product.title}`), '搜下架的')).items.some((i) => i.id === product.id), '下架后不该还搜得到')
  await must(put(`/api/admin/products/${product.id}/status`, { status: 'ON' }), '上架')
  done('管理端改价：商品页马上变，老订单不变；下架后马上搜不到')

  // ---- AI ----
  const status = await must(get('/api/ai/status'), 'AI 状态')
  const guide = await must(post('/api/ai/guide', { text: '想买个露营用的帐篷，500以内' }, user), '导购')
  check(guide.products.length > 0 && guide.products.every((x) => x.stock > 0 && x.price <= 50000), JSON.stringify(guide.intent))
  const hot = (await must(get('/api/home'), '首页')).hot.map((x) => x.id)
  let summary
  for (const id of hot) { summary = await must(get(`/api/ai/review-summary/${id}`), '评价总结'); if (summary.good.length) break }
  check(summary.good[0].quote.includes(summary.good[0].point), '原话里应该真的有这个要点')
  done(`AI（${status.mode === 'demo' ? '演示模式' : status.model}）：导购推荐 ${guide.products.length} 件；评价总结“${summary.summary}”`)

  // ---- 管理端查询 ----
  const paths = ['dashboard', 'categories', 'products?keyword=耳机', 'stocks?low=true', `stocks/${sku.id}/logs`, 'promotions', 'coupons', 'orders?type=SECKILL',
    `orders/${made.orderId}`, 'synonyms', 'search/index', 'seckill/events', 'versions']
  for (const path of paths) await must(get(`/api/admin/${path}`, admin), `管理端 ${path}`)
  const tried = await must(post('/api/admin/price/try', { items: [{ skuId: sku.id, quantity: 2 }], couponId: 2 }, admin), '试算')
  check(tried.pay < tried.origin, '试算应该有优惠')
  check((await get('/api/admin/dashboard', user)).code === 403, '普通用户不该能看管理端')
  done(`管理端 ${paths.length} 个查询接口和试算都通，普通用户进不去`)
  console.log('\n主线全部走通')
} catch (e) {
  console.error(`\n没走通：${e.message}`)
  process.exitCode = 1
} finally {
  process.exit(process.exitCode)
}
