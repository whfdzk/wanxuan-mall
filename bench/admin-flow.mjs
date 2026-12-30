// 管理端的写操作走一遍：类目、商品和规格、库存、活动、优惠券、同义词、秒杀场次、版本开关。造的东西最后会删掉或停掉
// 用法：node bench/admin-flow.mjs
import { call, get, must, newId, post, sleep } from './lib.mjs'

let step = 0
const done = (text) => console.log(`${String(++step).padStart(2)}. 通过  ${text}`)
const check = (ok, text) => { if (!ok) throw new Error(`第 ${step + 1} 步不对：${text}`) }
const at = (hours) => { const d = new Date(Date.now() + hours * 36e5); const p = (n) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:00` }
const login = async (phone, password) => (await must(post('/api/auth/login', { phone, password }), '登录')).token
const refused = async (promise, text) => { const r = await promise; check(r.code !== 0, text); return r.msg }

try {
  const admin = await login('13900000001', 'admin123'), user = await login('13800000002', '123456')
  const put = (path, body) => call('PUT', `/api/admin/${path}`, body, admin)
  const add = (path, body) => post(`/api/admin/${path}`, body, admin)
  const del = (path) => call('DELETE', `/api/admin/${path}`, undefined, admin)
  const read = (path) => must(get(`/api/admin/${path}`, admin), path)
  const tag = newId()

  // ---- 类目 ----
  await must(add('categories', { parentId: 10, name: `测试${tag}`, art: 'ball', sort: 99 }), '加类目')
  const category = (await read('categories')).flatMap((c) => c.children).find((c) => c.name === `测试${tag}`)
  const why = await refused(del('categories/11'), '有商品的类目不该删得掉')
  done(`类目：能加，有商品的删不了（${why}）`)

  // ---- 商品和规格 ----
  const skus = ['红色', '黑色'].flatMap((c) => ['S', 'M'].map((s) => ({ values: [c, s], price: 20000, stock: 8 })))
  const body = { categoryId: category.id, brand: '测试牌', title: `荧光测试球衣${tag}`, subtitle: '测试', attrs: [{ name: '材质', value: '网布' }], specNames: ['颜色', '尺码'], skus }
  const id = await must(add('products', body), '加商品')
  await sleep(300)
  check((await must(get(`/api/search?q=荧光测试球衣${tag}`), '搜索')).items[0]?.id === id, '新商品应该马上搜得到')
  await must(put(`products/${id}`, { ...body, skus: [...skus.slice(1), { values: ['蓝色', 'S'], price: 30000, stock: 5 }] }), '改规格')
  let detail = await must(get(`/api/products/${id}`), '详情')
  check(detail.skus.length === 4 && !detail.skus.some((s) => s.specText === '红色/S') && detail.skus.some((s) => s.specText === '蓝色/S'), detail.skus.map((s) => s.specText).join())
  await refused(put(`products/${id}`, { ...body, skus: [...skus, skus[0]] }), '重复的规格不该存得进去')
  done('商品：新建马上能搜到；去掉一种规格、加一种规格都对，重复的存不进去')

  // ---- 库存 ----
  const sku = detail.skus[0]
  await must(add('stocks/adjust', { skuId: sku.id, delta: -3, note: '盘点' }), '减库存')
  await refused(add('stocks/adjust', { skuId: sku.id, delta: -100, note: '' }), '库存不该减成负数')
  const logs = await read(`stocks/${sku.id}/logs`)
  check(logs.items[0].delta === -3 && logs.items[0].reason === '人工调整', JSON.stringify(logs.items[0]))
  done(`库存：减 3 件，流水记下“${logs.items[0].reason}，${logs.items[0].refNo}”，减成负数被拦`)

  // ---- 活动 ----
  const promo = await must(add('promotions', { name: `测试折扣${tag}`, type: 'DISCOUNT', scopeType: 'PRODUCT', scopeIds: [id], rule: { rate: 70 }, startAt: at(-1), endAt: at(2) }), '加活动')
  detail = await must(get(`/api/products/${id}`), '详情')
  check(detail.skus[0].finalPrice === detail.skus[0].price * 0.7, `应该马上七折：${detail.skus[0].finalPrice}`)
  await refused(add('promotions', { name: '填错的', type: 'FULL_CUT', scopeType: 'ALL', scopeIds: [], rule: [{ full: 100, cut: 200 }], startAt: at(-1), endAt: at(2) }), '满 1 减 2 不该存得进去')
  // ---- 券 ----
  const couponForm = { name: `测试券${tag}`, type: 'CUT', threshold: 10000, cut: 1000, rate: 100, maxCut: 0, scopeType: 'PRODUCT', scopeIds: [id], total: 1, perUser: 1, startAt: at(-1), endAt: at(2) }
  const coupon = await must(add('coupons', couponForm), '加券')
  await must(post(`/api/coupons/${coupon}/claim`, {}, user), '领券')
  await refused(post(`/api/coupons/${coupon}/claim`, {}, user), '每人限领一张')
  await refused(post(`/api/coupons/${coupon}/claim`, {}, await login('13800000003', '123456')), '只发了一张，第二个人不该领得到')
  await refused(put(`coupons/${coupon}`, { ...couponForm, endAt: at(1) }), '已经有人领了，结束时间不该能往前提')
  await must(put(`coupons/${coupon}`, { ...couponForm, endAt: at(3) }), '结束时间往后延')
  const tried = await must(add('price/try', { items: [{ skuId: sku.id, quantity: 1 }], couponId: coupon }), '试算')
  done(`活动和券：七折马上生效；券只有一张，第二个人领不到，领走后到期时间只能往后延；试算 ${tried.steps.map((s) => `${s.rule} -${s.amount / 100} 元`).join('，')}`)
  await must(put(`promotions/${promo}/status`, { status: 'OFF' }), '停活动')
  await must(put(`coupons/${coupon}/status`, { status: 'OFF' }), '停券')

  // ---- 同义词 ----
  const before = (await must(get(`/api/search?q=夜光球服`), '搜索')).items.some((i) => i.id === id)
  await must(add('synonyms', { words: ['荧光测试球衣', '夜光球服'] }), '加同义词')
  const after = (await must(get(`/api/search?q=夜光球服`), '搜索')).items.some((i) => i.id === id)
  check(!before && after, `加之前 ${before}，加之后 ${after}`)
  await must(del(`synonyms/${(await read('synonyms')).find((s) => s.words.includes('夜光球服')).id}`), '删同义词')
  done('同义词：加上“夜光球服”马上能搜到，不用重建索引')

  // ---- 秒杀场次 ----
  const stock = async () => (await read(`products/${id}`)).skus.find((s) => s.id === sku.id).stock
  const had = await stock()
  const event = await must(add('seckill/events', { name: `测试场${tag}`, startAt: at(1), endAt: at(2), items: [{ skuId: sku.id, price: 5000, total: 4 }] }), '建场次')
  check(await stock() === had - 4, '建场次应该从普通库存里划走 4 件')
  await refused(add('seckill/events', { name: '太多', startAt: at(1), endAt: at(2), items: [{ skuId: sku.id, price: 5000, total: 999 }] }), '库存不够不该建得成')
  await must(del(`seckill/events/${event}`), '删场次')
  check(await stock() === had, '删掉场次应该还回来')
  done('秒杀场次：建的时候划走 4 件，删掉就还回来，库存不够建不成')

  // ---- 版本开关 ----
  await must(put('versions', { module: 'spec', version: 1 }), '切到第一版')
  const flat = (await must(get(`/api/search?q=荧光测试球衣${tag}`), '搜索')).items.filter((i) => i.id === id).length
  await must(put('versions', { module: 'spec', version: 3 }), '切回来')
  check(flat === 4, `第一版应该 4 种规格占 4 格，实际 ${flat}`)
  done('版本开关：切到规格第一版，同一件商品占了 4 格')

  await must(put(`products/${id}/status`, { status: 'OFF' }), '下架')
  console.log('\n管理端写操作全部走通（留下一件下架的测试商品和一个测试类目）')
} catch (e) {
  console.error(`\n没走通：${e.message}`)
  process.exitCode = 1
} finally {
  process.exit(process.exitCode)
}
