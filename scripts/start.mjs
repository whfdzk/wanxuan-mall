// 一条命令全部启动：后端、管理端、用户端。start.cmd 和 start.sh 都是调它，这样 Windows 和 Mac 用同一份逻辑
import { spawn, spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, openSync, readFileSync, readdirSync, rmSync, statSync, writeFileSync } from 'node:fs'
import http from 'node:http'
import net from 'node:net'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..')
const RUN = join(ROOT, '.run')
const WIN = process.platform === 'win32'
mkdirSync(RUN, { recursive: true })
loadEnv(join(ROOT, 'local.env'))

const env = {
  ...process.env,
  SERVER_PORT: process.env.SERVER_PORT || '8080',
  ADMIN_PORT: process.env.ADMIN_PORT || '5173',
  APP_PORT: process.env.APP_PORT || '5174',
}

/** 不想每次敲一堆环境变量，就把它们写进项目根目录的 local.env，一行一个 名字=值 */
function loadEnv(file) {
  if (!existsSync(file)) return
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    const at = line.indexOf('=')
    if (at > 0 && !line.startsWith('#')) process.env[line.slice(0, at).trim()] ??= line.slice(at + 1).trim()
  }
}
function stop(message) {
  console.error(`\n[没启动成功] ${message}`)
  process.exit(1)
}
function step(name, command, args, cwd) {
  console.log(`> ${name}`)
  const r = spawnSync(command, args, { cwd, env, stdio: 'inherit', shell: WIN })
  if (r.status !== 0) stop(`${name} 这一步出错了，往上翻看具体原因`)
}
const portOpen = (host, port) => new Promise((resolve) => {
  const s = net.connect({ host, port: Number(port) }, () => { s.destroy(); resolve(true) })
  s.on('error', () => resolve(false))
  s.setTimeout(2000, () => { s.destroy(); resolve(false) })
})
const ping = () => new Promise((resolve) => {
  http.get(`http://127.0.0.1:${env.SERVER_PORT}/api/ping`, (res) => {
    let text = ''
    res.on('data', (d) => { text += d })
    res.on('end', () => resolve(text.includes('"ready":true')))
  }).on('error', () => resolve(false))
})

function background(name, port, command, args) {
  const log = openSync(join(RUN, `${name}.out.log`), 'w')
  const child = spawn(command, args, { cwd: ROOT, env, detached: true, stdio: ['ignore', log, log], windowsHide: true })
  child.unref()
  writeFileSync(join(RUN, `${name}.port`), port)
  // 后端自己写进程号：有的电脑上 java 命令只是个转接程序，这里拿到的 child.pid 不是真正的后端
  if (name !== 'server') writeFileSync(join(RUN, `${name}.pid`), String(child.pid))
  return child
}

// ---------- 先检查，缺什么说什么 ----------
const javaVersion = spawnSync('java', ['-version'], { encoding: 'utf8' }).stderr || ''
const major = Number(/version "(\d+)/.exec(javaVersion)?.[1] || 0)
if (major < 17) stop(`需要 JDK 17 或更新的版本，现在是 ${major || '没装'}。装好后把 bin 目录加进 PATH`)
const [dbHost, dbPort] = [env.DB_HOST || 'localhost', env.DB_PORT || '3306']
if (!(await portOpen(dbHost, dbPort))) stop(`连不上 MySQL（${dbHost}:${dbPort}），先把它启动`)
const [redisHost, redisPort] = [env.REDIS_HOST || 'localhost', env.REDIS_PORT || '6379']
if (!(await portOpen(redisHost, redisPort))) stop(`连不上 Redis（${redisHost}:${redisPort}），先把它启动`)
for (const [name, port] of [['后端', env.SERVER_PORT], ['管理端', env.ADMIN_PORT], ['用户端', env.APP_PORT]]) {
  if (await portOpen('127.0.0.1', port)) stop(`${name}要用的端口 ${port} 已经被占了。先运行 stop，或者换个端口`)
}

// ---------- 第一次要编译；后端代码改过会重新编译，没改过就用编译好的 ----------
const jar = join(ROOT, 'server', 'target', 'shop-server.jar')
if (needBuild(jar)) step('编译后端（第一次运行，或者代码改过）', 'mvn', ['-q', '-DskipTests', 'package'], join(ROOT, 'server'))
for (const [name, dir, dist] of [['管理端', 'admin', ['dist']], ['用户端', 'app', ['dist', 'build', 'h5']]]) {
  const home = join(ROOT, dir)
  if (existsSync(join(home, ...dist, 'index.html'))) continue
  if (!existsSync(join(home, 'node_modules'))) step(`安装${name}依赖`, 'npm', ['install', '--no-fund', '--no-audit'], home)
  step(`打包${name}`, 'npm', ['run', 'build'], home)
}

// ---------- 启动 ----------
console.log('> 启动后端')
rmSync(join(RUN, 'server.log'), { force: true })
const server = background('server', env.SERVER_PORT, 'java', ['-Xmx384m', '-Dfile.encoding=UTF-8',
  `-Dspring.pid.file=${join(RUN, 'server.pid')}`,
  // 日志让后端自己写文件。有的电脑上 java 是个转接程序，从外面接它的输出会接到空的
  `-Dlogging.file.name=${join(RUN, 'server.log')}`, '-jar', jar])
let died = false
server.on('exit', () => { died = true })
for (let i = 0; !(await ping()); i++) {
  if (died) stop('后端启动后退出了，原因在 .run/server.log 最后几行。最常见的是数据库密码不对，用环境变量 DB_PASSWORD 设置')
  if (i > 180) stop('后端三分钟还没准备好，看看 .run/server.log')
  if (i === 5) console.log('  第一次启动要建表、造几万个商品，大约一分钟')
  await new Promise((r) => setTimeout(r, 1000))
}
background('web', env.ADMIN_PORT, process.execPath, [join(ROOT, 'scripts', 'serve.mjs')])
await new Promise((r) => setTimeout(r, 800))

console.log(`
启动好了：
  用户端  http://localhost:${env.APP_PORT}     13800000001 / 123456
  管理端  http://localhost:${env.ADMIN_PORT}     13900000001 / admin123
  后端    http://localhost:${env.SERVER_PORT}
关掉用 ${WIN ? 'stop.cmd' : './start.sh stop'}，日志在 .run 目录。
`)
process.exit(0)

/** 要不要重新打包：没打过包，或者后端的代码、配置、建表脚本比包新 */
function needBuild(file) {
  if (!existsSync(file)) return true
  const built = statSync(file).mtimeMs
  const dirs = [join(ROOT, 'server', 'src', 'main'), join(ROOT, 'sql')]
  const files = dirs.flatMap((dir) => [dir, ...readdirSync(dir, { recursive: true }).map((name) => join(dir, name))])
  if (![join(ROOT, 'server', 'pom.xml'), ...files].some((one) => statSync(one).mtimeMs > built)) return false
  // 先删掉旧包。代码改了又改回去，Maven 会觉得内容没变，不重写这个包，包的时间就一直是旧的，每次启动都要白打包一遍
  try {
    rmSync(file, { maxRetries: 3 })
  } catch {
    console.error('\n后端代码改过，要重新打包，可是旧的包删不掉：多半是后端还开着。先运行 stop，再启动')
    process.exit(1)
  }
  return true
}
