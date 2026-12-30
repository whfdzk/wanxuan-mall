// 实测一：秒杀防超卖。100 件货，几千人同一瞬间来抢，三版各卖出几件、每秒扛多少
// 用法：node bench/1-seckill.mjs 1000 3000
import { cpus } from 'node:os'
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads'
import { ALL_V3, counters, get, ms, must, newId, post, resetCounters, run, settings, sleep, stat, table, users, warm } from './lib.mjs'

const LEVELS = process.argv.slice(2).map(Number).filter(Boolean)
if (!LEVELS.length) LEVELS.push(1000, 3000)
const TOTAL = 100

/** 货已经抢完了，后面的人还在涌进来：开几个线程不停地点“抢”，看每秒能打发走多少人 */
async function flood(itemId, people) {
  const SECONDS = 4, THREADS = Math.min(4, Math.max(1, cpus().length >> 2))
  const jobs = Array.from({ length: THREADS }, (_, i) => new Promise((resolve, reject) => {
    const worker = new Worker(new URL(import.meta.url), { workerData: { itemId, seconds: SECONDS, people: people.filter((_, n) => n % THREADS === i) } })
    worker.on('message', resolve)
    worker.on('error', reject)
  }))
  const parts = await Promise.all(jobs)
  return { perSecond: Math.round(parts.reduce((a, p) => a + p.count, 0) / SECONDS), wait: stat(parts.flatMap((p) => p.cost)) }
}

/** 上面开的线程里跑的就是它 */
async function floodWorker({ itemId, seconds, people }) {
  const end = performance.now() + seconds * 1000
  const cost = []
  let next = 0
  await Promise.all(Array.from({ length: 60 }, async () => {
    while (performance.now() < end) {
      const u = people[next++ % people.length]
      const t = performance.now()
      const r = await post(`/api/seckill/items/${itemId}/buy`, { requestId: newId(), addressId: u.addressId }, u.token)
      if (r.code === 0) cost.push(performance.now() - t)
    }
  }))
  parentPort.postMessage({ count: cost.length, cost })
  process.exit(0)
}

async function rush(version, people) {
  await settings({ versions: { ...ALL_V3, seckill: version } })
  const item = await must(post('/api/bench/seckill', { total: TOTAL }), '摆货')
  await resetCounters()
  const start = performance.now()
  const results = await Promise.all(people.map(async (u) => {
    const t = performance.now()
    let r = await post(`/api/seckill/items/${item.itemId}/buy`, { requestId: newId(), addressId: u.addressId }, u.token)
    const answered = performance.now() - t
    if (r.code !== 0) return { state: 'ERROR', answered, total: answered, message: r.msg }
    while (r.data.state === 'QUEUING') {
      await sleep(200)
      const q = await get(`/api/seckill/result/${r.data.token}`, u.token)
      if (q.code === 0) r = q
    }
    return { state: r.data.state, answered, total: performance.now() - t }
  }))
  const all = performance.now() - start
  await sleep(300)
  return { results, all, c: await counters(), report: await must(get(`/api/bench/seckill/${item.itemId}/report`), '对账'), itemId: item.itemId }
}

const main = () => run(async () => {
  const names = ['第一版 先查再减', '第二版 带条件减', '第三版 Redis 先扣再排队下单']
  const rows = []
  for (const count of LEVELS) {
    for (const v of [1, 2, 3]) {
      const people = await users(count)
      await warm(1200)
      const m = await rush(v, people)
      const done = m.results.filter((r) => r.state === 'DONE').length
      const f = await flood(m.itemId, people.slice(0, 1000))
      rows.push([count, names[v - 1], done, Math.max(0, m.report.orders - TOTAL), m.report.sameUser, m.results.filter((r) => r.state === 'ERROR').length,
        m.c.sqlReads + m.c.sqlWrites, ms(stat(m.results.map((r) => r.answered)).p95), ms(m.all), f.perSecond, ms(f.wait.p95)])
      await sleep(500)
    }
  }
  table(`秒杀：${TOTAL} 件货`, ['人数', '版本', '卖出', '超卖', '一人买到两件', '出错', 'SQL 条数', '95% 的人多久有回应', '全部处理完', '抢完以后每秒打发走多少人', '打发走一个人要多久（95%）'], rows)

  // 对账：把 Redis 里的数改错，看多久补回来
  await settings({ versions: ALL_V3 })
  const item = await must(post('/api/bench/seckill', { total: TOTAL }), '摆货')
  for (const wrong of [80, 130]) {
    await must(post(`/api/bench/seckill/${item.itemId}/break?stock=${wrong}`), '改错')
    const t = performance.now()
    for (;;) {
      const r = await must(get(`/api/bench/seckill/${item.itemId}/report`), '看库存')
      if (r.redisStock === TOTAL) break
      if (performance.now() - t > 30000) throw new Error('半分钟还没补回来')
      await sleep(200)
    }
    console.log(`对账：Redis 从 ${TOTAL} 被改成 ${wrong}，${ms(performance.now() - t)} 后自动补回 ${TOTAL}`)
  }
})

if (isMainThread) main()
else floodWorker(workerData)
