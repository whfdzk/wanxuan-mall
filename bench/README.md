# 实测脚本

只用 Node 自带功能，不用装包。后端要打开实测开关再跑（`flow.mjs`、`admin-flow.mjs` 不用）：

```
Windows:  $env:BENCH_ENABLED='true'  然后 .\start.cmd   （在 PowerShell 里敲。命令提示符里写成 set BENCH_ENABLED=true）
Mac:      BENCH_ENABLED=true ./start.sh
```

| 命令 | 测什么 | 大约多久 |
|---|---|---|
| `node bench/flow.mjs` | 主线走一遍 | 几秒 |
| `node bench/admin-flow.mjs` | 管理端的写操作走一遍 | 几秒 |
| `node bench/1-seckill.mjs 1000 3000` | 秒杀防超卖，数字是人数 | 半分钟 |
| `node bench/2-search.mjs` | 搜索准不准、多快；后面加 `million` 单独测一百万件 | 一分半 |
| `node bench/3-spec.mjs` | 改价改名后老订单变不变 | 几秒 |
| `node bench/4-price.mjs` | 一万种优惠组合差不差一分 | 几秒 |
| `node bench/5-order.mjs` | 超时关单晚多久、和付款撞上对不对 | 一分半 |

- 后端不在 8080 时，用环境变量 `SERVER_PORT` 或 `API_BASE=http://地址:端口` 指定。
- 会造专用的商品和用户，跑完自动删掉，不碰演示数据。
- 第一版本来就会超卖、会差钱，看到不对是正常的，这正是要看的东西。
- 结果会打印出来，也会追加到 `bench/out/结果.md`。看三版之间差几倍，不要看绝对值，每台电脑不一样。
- 一次只跑一个脚本，它们会互相改版本。
