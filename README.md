# 万选

一个完整的电商演示项目。一句话：**搜得到，算得清，抢不超**。

- 用户端：首页、分类、搜索和筛选、选规格、购物车、领券、结算、付款、部分退款、秒杀专场、AI 导购
- 管理端：商品和规格、类目、库存和流水、活动、优惠券、试算、订单处理、秒杀场次和看板、同义词和搜索索引、版本开关
- 五个核心模块各有三版，在管理端点一下就能切换，配着实测脚本看差别

> **商品、品牌、价格、评价全是程序造出来的演示数据**，品牌名是编的，和真实商家没有关系。商品图是代码画的。付款是模拟的，不会扣钱。

## 一、要装什么

| 软件 | 版本 | 检查命令 |
|---|---|---|
| JDK | 17 或更新 | `java -version` |
| Maven | 3.9 | `mvn -v` |
| Node.js | 22.12 或更新 | `node -v` |
| MySQL | 8.0 | 能连上就行，不用自己建库 |
| Redis | 5.0 或更新 | `redis-cli ping` 回 PONG |

搜索是自己用 Java 写的，不用装 Elasticsearch。内存建议 8 GB 以上。

## 二、启动

1. 先把 MySQL 和 Redis 启动。
2. 告诉项目你的数据库密码：在项目根目录新建一个 `local.env`，写上

   ```
   DB_USER=root
   DB_PASSWORD=你的密码
   ```
3. Windows 双击 `start.cmd`；Mac 在终端里运行 `./start.sh`（提示没有权限就先 `chmod +x start.sh`）。

第一次要下载依赖、编译、造 3 万个商品，大约五到十分钟；以后十几秒。看到“启动好了”就能打开：

| 地址 | 账号 | 密码 |
|---|---|---|
| 用户端 http://localhost:5174 | 13800000001（还有 13800000002、13800000003） | 123456 |
| 管理端 http://localhost:5173 | 13900000001 | admin123 |

关掉用 `stop.cmd`，Mac 用 `./start.sh stop`。改了后端代码，先关掉再启动，启动脚本会自己发现并重新编译；改了前端，要自己删掉对应的 `dist` 再启动。

建库、建表、造数据都是后端第一次启动时自己做的。想全部重来：先关掉，删掉数据库 `wanxuan_shop`，再启动一次。程序发现数据库是新的，会把 Redis 里的旧数据和 `data` 目录里的旧索引一起清掉（只清 `sp:` 开头的键，不碰 Redis 里别的东西），你浏览器里的登录也会失效，重新登录就行。

秒杀不用等：程序保证随时有一场正在抢、一场马上开始，每场两小时，结束自动收场。

## 三、边改边看

想改代码的话，三个部分分开启动更方便（后端也会读项目根目录的 `local.env`，密码不用再写一遍）：

```
cd server   然后 mvn spring-boot:run
cd admin    然后 npm install，再 npm run dev
cd app      然后 npm install，再 npm run dev
```

前端保存了马上能看到变化；后端改了 Java 要停下来重新启动。后端换了端口的话，两个前端要用 `API_BASE=http://localhost:新端口` 告诉它们。

想多加一种商品，在 `server/src/main/resources/demo/catalog.txt` 里加一行，再删库重来。注意：商品是照这份底稿挨个造出来的，加了一行，三万件商品会全变（比如 10294 号会从裙子变成面膜）。玩完要改回来，再重新导库。

## 四、能改的设置

写进 `local.env` 或者设成环境变量都行：

| 名字 | 默认 | 说明 |
|---|---|---|
| `SERVER_PORT` / `ADMIN_PORT` / `APP_PORT` | 8080 / 5173 / 5174 | 端口被占了就改 |
| `DB_HOST` `DB_PORT` `DB_NAME` `DB_USER` `DB_PASSWORD` | localhost 3306 wanxuan_shop root 空 | 数据库 |
| `REDIS_HOST` `REDIS_PORT` `REDIS_PASSWORD` `REDIS_DB` | localhost 6379 空 0 | Redis |
| `APP_SECKILL_VERSION` 等 | 3 | 五个模块用第几版：`SECKILL` `SEARCH` `SPEC` `PRICE` `ORDER`。`APP_` 开头的写进 `local.env` 时，要用 `start` 脚本启动才生效 |
| `APP_DEMO_PRODUCTS` | 30000 | 第一次启动造多少个商品 |
| `APP_HOLD_SECONDS` / `APP_SECKILL_HOLD_SECONDS` | 900 / 300 | 多少秒不付款就关单 |
| `BENCH_ENABLED` | false | 跑实测脚本才打开。它不用登录就能造用户、改配置，平时一定要关着 |
| `API_BASE` | http://127.0.0.1:8080 | 实测脚本和两个前端的开发服务器去哪里找后端 |
| `DATA_DIR` | data | 搜索索引存在哪个目录 |
| `PAY_SIGN_KEY` | demo-sign-key | 模拟付款回调的签名密钥。真要放到网上，一定换成自己的 |
| `AI_BASE_URL` `AI_MODEL` `AI_API_KEY` | DeepSeek 的地址、deepseek-chat、空 | 不填密钥就是演示模式，用本地规则回答，不联网 |

## 五、验证和实测

```
node bench/flow.mjs          主线走一遍：搜索 → 选规格 → 加购 → 用券结算 → 付款 → 部分退款 → 秒杀 → 关单还库存
node bench/admin-flow.mjs    管理端的写操作走一遍
cd server 然后 mvn test       自动测试（会另建一个 wanxuan_shop_test 库）
```

五个模块的实测脚本看 [bench/README.md](bench/README.md)，我们测出来的数字在 [docs/实测记录.md](docs/实测记录.md)。

## 六、常见报错

| 现象 | 原因和办法 |
|---|---|
| `Access denied for user 'root'` | 数据库密码不对，检查 `local.env` |
| `连不上 MySQL` / `连不上 Redis` | 没启动，或者端口不是默认的 |
| `端口 8080 已经被占了` | 先运行 stop；还不行就在 `local.env` 里换端口 |
| `需要 JDK 17` | 装了多个 JDK，把 17 的 bin 放到 PATH 最前面 |
| `Unable to rename shop-server.jar` | 后端还在运行就去编译了，先 stop |
| npm 安装很慢或卡住 | `npm config set registry https://registry.npmmirror.com` |
| 页面能开，数据加载不出来 | 后端没起来，看 `.run/server.log` 最后几行 |
| 第一次启动造商品时被关掉了，商品少一大截 | 删掉数据库重新来一次 |
| 直接在数据库里改了商品，搜索没变 | 搜索索引在内存里。去管理端“搜索”页点重建，或者重启 |
| 直接在数据库里改了秒杀库存 | 等几秒，对账会把 Redis 改成一样 |
| 改了版本开关，重启又回来了 | 正常，页面上只改内存；想固定就写环境变量 |
| PowerShell 里敲 `npm` 开头的命令，报 `npm.ps1`“禁止运行脚本” | 把 `npm` 换成 `npm.cmd`，后面照旧，比如 `npm.cmd run dev`；或者换到“命令提示符”窗口里敲。不用改系统设置 |

## 七、目录

```
server/   后端，Spring Boot 4.2，一个进程
admin/    管理端，Vue 3 + Element Plus
app/      用户端，uni-app 跑 H5
sql/      建表脚本、账号和活动等基础数据
bench/    实测脚本
docs/     架构说明、搜索原理、接口说明、实测记录
scripts/  启动和停止脚本的内容
```

跟着视频看的，照 [每一集看哪些代码.md](每一集看哪些代码.md) 打开文件。想看懂代码，从 [docs/架构说明.md](docs/架构说明.md) 开始。

## 八、还没做到的

写在前面，免得你踩到：

- **真的大模型没有接过。** AI 导购和评价总结现在用的是本地规则，流程都是真的，听得懂的话有限。接真模型的代码写好了，但没有真的发出去过，填好密钥重启以后，先在导购里试五六句。
- 付款是模拟的，没有接真的支付。
- 只在 Windows 上跑过，Mac 和 Linux 没有试过。
- 用户端只在浏览器里跑过，没有打成小程序和 App。
- 后端只按一台来写。要开两台以上，搜索索引、类目和活动的缓存得先改，架构说明第六节最后一问写了改哪里。
- 秒杀第二版有个没改的小毛病：抢到最后一件的人，因为断网把同一次点击又发了一遍，会看到“抢完了”，要去订单列表里才看得到那一单，货没有多卖。第三版没有这个问题。
- 真要放到网上给别人用，先把自带的账号密码和 `PAY_SIGN_KEY` 都换掉。

---
MIT 协议 · whfdzk
