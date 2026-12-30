// 把 50 种商品图拼成一张网页，方便一次看全。运行：npm run art，结果在 dist/art-sheet.html
import { mkdirSync, rmSync, writeFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'
import { resolve } from 'node:path'
import { build } from 'esbuild'

const temp = resolve('dist/art-temp.mjs')
mkdirSync('dist', { recursive: true })

// 画图函数是 TypeScript 写的，Node 不能直接跑，先转成普通 JS
await build({ entryPoints: ['src/components/art/index.ts'], bundle: true, format: 'esm', outfile: temp, logLevel: 'error' })
const { ARTS, drawArt } = await import(pathToFileURL(temp).href)
rmSync(temp)

/** 简单查一下标签有没有成对，以及有没有算出 NaN、undefined 这样的坏数字 */
function problemOf(content) {
  if (/NaN|undefined/.test(content)) return '有坏数字'
  const stack = []
  for (const [, close, name, selfClose] of content.matchAll(/<(\/?)([a-z]+)[^>]*?(\/?)>/g)) {
    if (selfClose) continue
    if (!close) stack.push(name)
    else if (stack.pop() !== name) return `</${name}> 没有配对`
  }
  return stack.length ? `<${stack.pop()}> 没有关上` : ''
}

const colors = ['', '酒红', '墨绿', '黑色', '白色', '天蓝', '姜黄', '米白']
let bad = 0
const cells = Object.keys(ARTS).map((key, i) => {
  const { name, bg, content } = drawArt(key, colors[i % colors.length], i + 1)
  const problem = problemOf(content)
  if (problem) {
    bad++
    console.log(`${key}：${problem}`)
  }
  return `<figure><svg viewBox="0 0 200 200" style="background:${bg}">${content}</svg><figcaption>${name} ${key}</figcaption></figure>`
})

const css = 'body{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:12px;font:13px sans-serif}figure{margin:0}svg{width:100%;border-radius:8px}'
writeFileSync('dist/art-sheet.html', `<!DOCTYPE html><meta charset="utf-8"><title>商品图</title><style>${css}</style>${cells.join('')}`)
console.log(`共 ${cells.length} 种，${bad} 种有问题，已写到 dist/art-sheet.html`)
