// 给打包好的两个前端当网页服务器，/api 开头的请求转给后端。只用于本机演示，正式上线用 Nginx
import { createReadStream, existsSync, statSync } from 'node:fs'
import http from 'node:http'
import { dirname, extname, join, normalize, sep } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const API_PORT = Number(process.env.SERVER_PORT || 8080)
const TYPES = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.ico': 'image/x-icon', '.json': 'application/json', '.woff2': 'font/woff2',
}

function proxy(req, res) {
  const target = http.request({ host: '127.0.0.1', port: API_PORT, method: req.method, path: req.url, headers: req.headers }, (r) => {
    res.writeHead(r.statusCode, r.headers)
    r.pipe(res)
  })
  target.on('error', () => {
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' })
    res.end(JSON.stringify({ code: 502, msg: '后端没有启动', data: null }))
  })
  req.pipe(target)
}

function serve(dir, port) {
  http.createServer((req, res) => {
    if (req.url.startsWith('/api/')) return proxy(req, res)
    let file
    try {
      file = normalize(join(dir, decodeURIComponent(req.url.split('?')[0])))
    } catch {
      res.writeHead(400)
      return res.end()
    }
    // 防止用 ../ 跑到目录外面去读别的文件
    if (file !== dir && !file.startsWith(dir + sep)) { res.writeHead(403); return res.end() }
    if (!existsSync(file) || statSync(file).isDirectory()) file = join(dir, 'index.html')
    res.writeHead(200, { 'Content-Type': TYPES[extname(file)] || 'application/octet-stream' })
    createReadStream(file).pipe(res)
  }).listen(port)
}

serve(join(ROOT, 'admin', 'dist'), Number(process.env.ADMIN_PORT || 5173))
serve(join(ROOT, 'app', 'dist', 'build', 'h5'), Number(process.env.APP_PORT || 5174))
