// 商品搜索实测：准不准、多快、二三十万件商品时怎么样
// 用法：node bench/2-search.mjs [judge|speed|big|table]，不写就全跑。后端要用 BENCH_ENABLED=true 启动
//   judge  100 条标好“什么算对”的搜索词，三版各搜一遍（约半分钟）
//   speed  现有商品，三版各搜 500 次（约半分钟）
//   big    在后端内存里造 20 万、30 万件，测第二、三版（约一分钟）
//   million 一百万件，写明才跑（约半分钟）
//   table  往临时表灌 20 万行，测第一版的 LIKE，测完删表（约一分钟）
import { readFileSync } from 'node:fs'
import { call, ms, must, post, run, stat, table } from './lib.mjs'

const cases = JSON.parse(readFileSync(new URL('./queries.json', import.meta.url), 'utf8'))
const words = cases.map((c) => c.q)
/** 100 条词循环取，凑够 n 次。三版用的是一模一样的一串 */
const repeat = (n) => Array.from({ length: n }, (_, i) => words[i % words.length])

const NAMES = { 1: '第一版 LIKE', 2: '第二版 倒排，只看标题', 3: '第三版 同义词加打分' }
const percent = (v) => `${(v * 100).toFixed(1)}%`
const average = (list, value) => list.reduce((sum, x) => sum + value(x), 0) / (list.length || 1)

const search = (path, body, step) => must(post(`/api/bench/search/${path}`, body), step)
const drop = (path) => call('DELETE', `/api/bench/search/${path}`)

/** 前 10 条准确率：前 10 条里对的 ÷ 10；该找到的不足 10 件，就除以该找到的件数 */
const top10 = (s) => s.topRight / s.top
/** 找全率：找到的对的 ÷ 该找到的 */
const recall = (s) => s.found / s.should
/** 全部结果里有多少是对的。找得全的同时有没有带出一堆不相干的，看这一列 */
const clean = (s) => (s.total ? s.found / s.total : 0)

async function judge() {
  const scores = {}
  for (const version of [1, 2, 3]) {
    scores[version] = await search('judge', { version, cases: cases.map(({ q, want }) => ({ q, want })) }, `第 ${version} 版打分`)
    scores[version].forEach((s, i) => { s.type = cases[i].type })
  }
  // “店里没有”的词，正确答案是什么都不返回，不能和别的混在一起算平均
  const missing = (s) => cases.find((c) => c.q === s.q).want.none
  const odd = scores[3].filter((s) => !missing(s) && !s.should)
  if (odd.length) console.log(`这几条在现有商品里一件符合的都没有，不参加评分：${odd.map((s) => s.q).join('、')}`)
  const real = (v) => scores[v].filter((s) => !missing(s) && s.should)
  const none = (v) => scores[v].filter(missing)

  table(`搜索准不准（${real(3).length} 条店里有货的词）`, ['版本', '前 10 条准确率', '找全率', '全部结果里对的占', '一条都没搜到', '放宽过条件'],
    [1, 2, 3].map((v) => [NAMES[v], percent(average(real(v), top10)), percent(average(real(v), recall)), percent(average(real(v), clean)),
      `${real(v).filter((s) => !s.total).length} 条`, `${real(v).filter((s) => s.relaxed).length} 条`]))

  const types = [...new Set(real(3).map((s) => s.type))]
  table('分类型看：前 10 条准确率 / 找全率', ['类型', '条数', '第一版', '第二版', '第三版'], types.map((type) => {
    const of = (v) => real(v).filter((s) => s.type === type)
    return [type, of(3).length, ...[1, 2, 3].map((v) => `${percent(average(of(v), top10))} / ${percent(average(of(v), recall))}`)]
  }))

  table(`店里没有的东西（${none(3).length} 条，返回 0 条才对）`, ['搜索词', '第一版', '第二版', '第三版'],
    none(3).map((s, i) => [s.q, ...[1, 2, 3].map((v) => `${none(v)[i].total} 条${none(v)[i].relaxed ? '（标明放宽过）' : ''}`)]))

  const weak = real(3).filter((s) => top10(s) < 1 || recall(s) < 0.9)
  table('第三版没做好的', ['搜索词', '前 10 条准确率', '找全率', '该找到', '搜出来', '放宽过'],
    weak.map((s) => [s.q, percent(top10(s)), percent(recall(s)), s.should, s.total, s.relaxed ? '是' : '']))
}

async function speed() {
  const rows = []
  for (const version of [1, 2, 3]) {
    const t = stat(await search('speed', { version, queries: repeat(500) }, `第 ${version} 版测速`))
    rows.push([NAMES[version], ms(t.p50), ms(t.p95), ms(t.max)])
  }
  table('现有商品，各搜 500 次（后端里量的，不含网络）', ['版本', '中位数', '95% 在这以内', '最慢'], rows)
}

async function big(counts = [200000, 300000]) {
  const rows = []
  for (const count of counts) {
    for (const version of [2, 3]) {
      const r = await search('big', { version, count }, `建 ${count} 件的索引`)
      const t = stat(await search('big/speed', { version, queries: repeat(500) }, '测速'))
      rows.push([`${count / 10000} 万件，${NAMES[version].slice(0, 3)}`, r.terms, ms(r.buildMs), `${r.arrayMb} MB`, `${r.heapMb} MB`,
        `${r.fileMb} MB`, ms(r.loadMs), ms(t.p50), ms(t.p95)])
      await drop('big')
    }
  }
  table(`${counts.map((c) => c / 10000).join('、')} 万件商品的索引（只放内存，不进数据库）`, ['规模', '多少个词', '分词加建索引', '数组占', '堆内存多用', '文件大小', '从文件读回', '搜索中位数', '95%'], rows)
}

async function like() {
  const count = 200000
  const fillMs = await search('table', { version: 1, count }, '灌临时表')
  try {
    const t = stat(await search('table/speed', { version: 1, queries: repeat(100) }, '测 LIKE'))
    table(`第一版：${count / 10000} 万行的表，LIKE 搜 100 次（灌数据用了 ${ms(fillMs)}）`, ['中位数', '95% 在这以内', '最慢'], [[ms(t.p50), ms(t.p95), ms(t.max)]])
  } finally {
    await drop('table')
  }
}

/** 一百万件：后端堆内存只有 384 MB，要单独跑，所以不在默认的几段里 */
const million = () => big([1000000])

const parts = { judge, speed, big, table: like }
run(async () => {
  const only = process.argv[2]
  if (only === 'million') parts.million = million
  if (only && !parts[only]) throw new Error(`没有 ${only} 这一段，可以写 ${Object.keys(parts).join('、')}`)
  try {
    for (const [name, part] of Object.entries(parts)) if (!only || only === name) await part()
  } finally {
    await drop('big')
    await drop('table')
  }
})
