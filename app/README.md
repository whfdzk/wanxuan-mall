# 万选 用户端

uni-app（Vue 3 + Vite + TypeScript），跑在浏览器里（H5）。先把后端启动好，再启动这里。

## 启动

```bash
npm install
npm run dev
```

打开 <http://localhost:5174>。要改端口或后端地址，把 `.env.example` 复制成 `.env.local` 再改。

- Node 22.12 以上最合适；Node 20 也能用，安装时会提示 `Unsupported engine`，不影响运行。
- 演示账号：`13800000001` / `123456`，登录页点“帮我填上”就行。

## 其他命令

| 命令 | 做什么 |
|---|---|
| `npm run check` | 类型检查 |
| `npm run build` | 打包，结果在 `dist/build/h5`。放到静态服务器上时，要把 `/api` 转发给后端 |
| `npm run art` | 把 50 种商品图拼成一张网页 `dist/art-sheet.html`，改了画图代码后用它看一遍 |

## 代码在哪

```
src/
  api/             调后端接口，一类业务一个文件；request.ts 是统一封装
  types/           接口数据的类型
  stores/          几个页面共用的数据：登录、购物车、类目、搜索历史
  utils/           金额、跳转、倒计时、分页、轮询、规格选择等小工具
  components/      多个页面都用的组件
  components/art/  商品图，全部用代码画，没有图片文件
  pages/           页面；只有某个页面自己用的组件，和它放在同一个目录
  styles/          颜色和公共样式
```

## 想看重点从这里开始

| 想看什么 | 看哪里 |
|---|---|
| 选了颜色后，没货的尺码怎么变灰 | `utils/sku.ts`、`pages/product/SkuSheet.vue` |
| 优惠分到每件多少的小票 | `components/MoneyReceipt.vue`、`utils/receipt.ts` |
| 手机时间不准，倒计时为什么还准 | `utils/serverClock.ts`、`utils/useCountdown.ts` |
| 抢购排队，刷新页面也不丢 | `pages/seckill/useSeckillBuy.ts` |
| 网断了再点一次，为什么不会下两单 | `utils/requestId.ts`、`pages/checkout/index.vue` |
| 搜索结果的筛选和数量 | `pages/result/FilterDrawer.vue` |
| 商品图怎么画出来的 | `components/art/paint.ts`、`components/ProductArt.vue` |

## 加一种商品图

1. 在 `components/art/` 里挑一个相近的文件，照着写一个画图函数，画布是 200×200。
2. 加到这个文件最下面的对象里，键就是接口返回的 `art`。
3. 运行 `npm run art` 看一眼效果。
