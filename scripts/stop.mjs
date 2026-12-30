// 只关 start 启动的那两个进程。进程号重启电脑以后可能分给别的程序，
// 所以关之前先核对：这个进程号现在是不是这个项目的程序，不是就不动它
import { spawnSync } from 'node:child_process'
import { existsSync, readFileSync, rmSync } from 'node:fs'
import { dirname, join, sep } from 'node:path'
import { fileURLToPath } from 'node:url'

const RUN = join(dirname(fileURLToPath(import.meta.url)), '..', '.run')
const WIN = process.platform === 'win32'

function isOurs(pid) {
  // ourPids 在文件最后：问系统，现在在跑的程序里，哪些是从这个项目的目录启动的
  // 问一次就够，记下来，两个进程都用它
  isOurs.pids ??= ourPids()
  // 不看端口：后端刚开始启动，端口还没打开，也要能关掉
  // 进程号不在里面，说明原来的程序早就没了，这个号已经是别人的
  return isOurs.pids.includes(Number(pid))
}

for (const [name, label] of [['web', '网页'], ['server', '后端']]) {
  const file = join(RUN, `${name}.pid`)
  if (!existsSync(file)) { console.log(`${label}没有在运行`); continue }
  const pid = readFileSync(file, 'utf8').trim()
  // 是我们的才关；不是，只删掉这条记录
  if (isOurs(pid)) {
    if (WIN) spawnSync('taskkill', ['/PID', pid, '/F'])
    else process.kill(Number(pid))
    console.log(`${label}已关闭`)
  } else {
    console.log(`${label}早就停了，没动别的程序`)
  }
  rmSync(file)
}

/** 问系统：现在在跑的程序里，哪些的启动命令带着这个项目的目录。Windows 问 PowerShell，Mac 和 Linux 问 pgrep */
function ourPids() {
  const dir = join(RUN, '..') + sep
  const ask = 'Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -and $_.CommandLine.IndexOf($env:OUR_DIR, [StringComparison]::OrdinalIgnoreCase) -ge 0 } | ForEach-Object { $_.ProcessId }'
  const r = WIN
    ? spawnSync('powershell', ['-NoProfile', '-Command', ask], { env: { ...process.env, OUR_DIR: dir }, encoding: 'utf8', windowsHide: true })
    : spawnSync('pgrep', ['-f', dir.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')], { encoding: 'utf8' })
  // pgrep 一个都没找到时返回 1，不算出错
  if (r.error || r.status > (WIN ? 0 : 1)) {
    console.error('查不到电脑上正在跑的程序，怕关错，先什么都没动。可以自己在任务管理器里结束这个项目的 java 和 node')
    process.exit(1)
  }
  return r.stdout.split(/\s+/).filter(Boolean).map(Number)
}
