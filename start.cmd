@echo off
chcp 65001 >nul
cd /d "%~dp0"
where node >nul 2>nul || (echo 没有找到 Node.js，先安装 Node 22.12 或更新的版本 & pause & exit /b 1)
node scripts\start.mjs
if errorlevel 1 pause
