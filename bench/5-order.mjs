// 实测五：超时关单。晚了几秒；用户正好在到点那一刻付款，会不会收了钱又没了货
import { ALL_V3, get, ms, must, newId, post, run, settings, sleep, table, users } from './lib.mjs'

const HOLD = 4, SCAN = 10, COUNT = 200

/** 一口气下 200 单，每单一件 */
async function placeAll(people, skuId) {
  return Promise.all(people.map(async (u) => {
    const r = await must(post('/api/orders', { requestId: newId(), items: [{ skuId, quantity: 1 }], addressId: u.addressId }, u.token), '下单')
    return { user: u, id: r.orderId, expireAt: Date.now() + HOLD * 1000 }
  }))
}

async function lateness(version, people) {
  await settings({ versions: { ...ALL_V3, order: version }, holdSeconds: HOLD, scanSeconds: SCAN })
  const { skuId } = await must(post('/api/bench/product', { total: 500 }), '造商品')
  await placeAll(people, skuId)
  let r
  for (let i = 0; i < 30; i++) {
    await sleep(1000)
    r = await must(get(`/api/bench/sku/${skuId}/report`), '看关了几单')
    if (Number(r.closed) >= COUNT) break
  }
  return r
}

/** 200 个人都在到点前后付款，做两轮。付款成功的订单必须还在；钱付了但订单关了的，必须退钱 */
async function race(version, people) {
  // 第一版扫得勤一点，才能让“扫到”和“付款”撞上，不然大多在扫之前就付完了
  await settings({ versions: { ...ALL_V3, order: version }, holdSeconds: HOLD, scanSeconds: 1 })
  const { skuId } = await must(post('/api/bench/product', { total: 500 }), '造商品')
  const orders = await placeAll(people, skuId)
  const bills = await Promise.all(orders.map((o) => must(post('/api/pay/create', { orderId: o.id }, o.user.token), '建支付单')))
  const results = await Promise.all(orders.map(async (o, i) => {
    await sleep(Math.max(0, o.expireAt - Date.now() + (i % 20) * 60 - 100))
    return must(post(`/api/pay/mock/${bills[i].payNo}/confirm`, {}, o.user.token), '付款')
  }))
  await sleep(2500)
  const r = await must(get(`/api/bench/sku/${skuId}/report`), '对账')
  return { success: results.filter((x) => x.success).length, returned: results.filter((x) => !x.success).length,
    lost: Number(r.paidButClosed), gap: 500 - r.stock - Number(r.held) }
}

run(async () => {
  const names = [`第一版 每 ${SCAN} 秒扫一次全表`, '第二版 到点关，不看状态', '第三版 只走规定的路，加慢扫']
  const rows = []
  const people = await users(COUNT)
  for (const v of [1, 2, 3]) {
    const a = await lateness(v, people)
    const rounds = [await race(v, people), await race(v, people)]
    const sum = (k) => rounds.reduce((x, r) => x + r[k], 0)
    rows.push([names[v - 1], a.closed, ms(Number(a.avgLateMs)), ms(Number(a.maxLateMs)), sum('success'), sum('returned'), sum('lost'), sum('gap')])
  }
  table(`超时关单：${COUNT} 个订单 ${HOLD} 秒不付款；另外两轮各 ${COUNT} 人卡着到点那一刻付款`,
    ['版本', '关掉订单', '平均晚了', '最多晚了', '卡点付款成功', '晚了一步，钱自动退回', '付了钱却被关掉', '库存差几件'], rows)
})
