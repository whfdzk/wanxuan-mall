// 实测脚本共用的小工具，只用 Node 自带的功能，不用装任何包
import http from 'node:http'
import { appendFileSync, mkdirSync } from 'node:fs'
import { cpus, freemem, totalmem } from 'node:os'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

export const API_BASE = process.env.API_BASE || `http://127.0.0.1:${process.env.SERVER_PORT || 8080}`
const url = new URL(API_BASE)
const agent = new http.Agent({ keepAlive: true, maxSockets: 4000, maxFreeSockets: 4000 })

/** 发一个请求，返回 {code,msg,data}。网络错误也变成一个结果，不中断整场测试 */
export function call(method, path, body, token) {
  return new Promise((resolve) => {
    const text = body === undefined ? null : JSON.stringify(body)
    const headers = {}
    if (text) Object.assign(headers, { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(text) })
    if (token) headers.Authorization = `Bearer ${token}`
    const req = http.request({ host: url.hostname, port: url.port, method, path: encodeURI(path), headers, agent }, (res) => {
      const parts = []
      res.on('data', (d) => parts.push(d))
      res.on('end', () => {
        try { resolve(JSON.parse(Buffer.concat(parts).toString())) } catch { resolve({ code: -2, msg: '返回的不是 JSON' }) }
      })
    })
    req.on('error', (e) => resolve({ code: -1, msg: e.message }))
    if (text) req.write(text)
    req.end()
  })
}
export const get = (path, token) => call('GET', path, undefined, token)
export const post = (path, body, token) => call('POST', path, body ?? {}, token)

/** 要求必须成功，不成功就停下来说清楚是哪一步 */
export async function must(promise, step) {
  const r = await promise
  if (r.code !== 0) throw new Error(`${step} 失败：${r.msg}（code ${r.code}）`)
  return r.data
}

export const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let n = 0
export const newId = () => `b${Date.now().toString(36)}${(n++).toString(36)}`

/** 先把连接建好。不然几千个连接同时去建，测到的是系统建连接的速度 */
export async function warm(count) {
  for (let i = 0; i < count; i += 200) await Promise.all(Array.from({ length: Math.min(200, count - i) }, () => get('/api/ping')))
  // 上面每批用的是同一拨连接，这里真正把数量撑起来
  for (let c = 400; c <= count; c += 400) await Promise.all(Array.from({ length: c }, () => get('/api/ping')))
}

export const settings = (s) => must(post('/api/bench/settings', s), '改设置（后端要用 BENCH_ENABLED=true 启动）')
export const counters = () => must(get('/api/bench/counters'), '看计数')
export const resetCounters = () => must(post('/api/bench/counters/reset'), '清计数')
export const ALL_V3 = { seckill: 3, search: 3, spec: 3, price: 3, order: 3 }

/** 造一批登录好的用户，每人一个地址 */
export const users = (count) => must(post('/api/bench/users', { count }), '造用户')

/** 付款：建支付单，再到模拟渠道点确认 */
export async function pay(token, orderId) {
  const bill = await post('/api/pay/create', { orderId }, token)
  if (bill.code !== 0) return { success: false, message: bill.msg }
  const r = await post(`/api/pay/mock/${bill.data.payNo}/confirm`, {}, token)
  return r.code === 0 ? r.data : { success: false, message: r.msg }
}

/** 固定种子的随机数，三版用的是一模一样的一串请求，才能比 */
export function seeded(seed) {
  let s = seed
  return () => {
    s = (s * 1103515245 + 12345) % 2147483648
    return s / 2147483648
  }
}

export function stat(list) {
  if (!list.length) return { avg: 0, p50: 0, p95: 0, max: 0 }
  const s = [...list].sort((a, b) => a - b)
  const at = (p) => s[Math.min(s.length - 1, Math.floor(s.length * p))]
  return { avg: s.reduce((a, b) => a + b, 0) / s.length, p50: at(0.5), p95: at(0.95), max: s.at(-1) }
}
export const ms = (v) => (v >= 1000 ? `${(v / 1000).toFixed(2)} 秒` : `${v < 10 ? v.toFixed(1) : Math.round(v)} 毫秒`)

/** 打印成 Markdown 表格，同时存一份到 bench/out，抄进实测记录 */
export function table(title, head, rows) {
  const text = [`### ${title}`, '', `测于 ${new Date().toLocaleString('zh-CN')}，${cpus()[0].model.trim()}，${cpus().length} 线程，`
    + `内存 ${Math.round(totalmem() / 2 ** 30)} GB（当时空闲 ${(freemem() / 2 ** 30).toFixed(1)} GB）`, '',
  `| ${head.join(' | ')} |`, `|${head.map(() => '---').join('|')}|`, ...rows.map((r) => `| ${r.join(' | ')} |`), ''].join('\n')
  console.log(`\n${text}`)
  const dir = join(dirname(fileURLToPath(import.meta.url)), 'out')
  mkdirSync(dir, { recursive: true })
  appendFileSync(join(dir, '结果.md'), text + '\n')
}

/** 跑完一定把设置改回第三版、把造的数据清掉 */
export async function run(main) {
  try {
    await main()
  } catch (e) {
    console.error(`\n出错了：${e.message}`)
    process.exitCode = 1
  } finally {
    await post('/api/bench/settings', { versions: ALL_V3, holdSeconds: 900, seckillHoldSeconds: 300, scanSeconds: 30 })
    await post('/api/bench/cleanup')
    agent.destroy()
  }
}
