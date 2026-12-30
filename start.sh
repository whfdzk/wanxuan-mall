#!/bin/sh
# 启动：./start.sh    关闭：./start.sh stop
cd "$(dirname "$0")" || exit 1
command -v node >/dev/null || { echo "没有找到 Node.js，先安装 Node 22.12 或更新的版本"; exit 1; }
if [ "$1" = "stop" ]; then node scripts/stop.mjs; else node scripts/start.mjs; fi
