# 万选 · 管理端

Vue 3 + Vite 6 + TypeScript + Element Plus。需要 Node.js 20 或更新的版本，先把后端启动好。

```bash
npm install
npm run dev      # 打开 http://localhost:5173
npm run build    # 检查类型并打包到 dist/
```

演示账号：`13900000001` / `admin123`。

## 改端口、改后端地址

把 `.env.example` 复制成 `.env.local` 再改，或者直接设环境变量：

| 变量 | 默认 | 用处 |
|---|---|---|
| `ADMIN_PORT` | `5173` | 管理端自己的端口 |
| `API_BASE` | `http://localhost:8080` | 后端地址，开发时 `/api` 会转发过去 |

打包后的页面请求的是同一个地址下的 `/api`，部署时让静态服务器把 `/api` 转给后端。

## 目录

```
src/
  api/          一个文件对应接口说明里的一块；request.ts 是统一的请求封装，types/ 是全部类型
  components/   到处都用的小组件。PriceTag 是价签，ReceiptBill 是小票，ProductArt 按代号画商品图
  composables/  重复的逻辑：分页列表、加载数据、提交操作
  layout/       顶上的菜单
  router/       页面地址，和“没登录不让进”的检查
  stores/       登录用户、类目树
  styles/       theme.css 是配色，base.css 是公共样式
  utils/        金额、日期、优惠规则翻译成人话、商品图的线条
  views/        一个文件夹一个页面
```

两个最值得看的地方：

- 规格矩阵：`views/products/specMatrix.ts`（怎么排出所有组合）→ `useProductDraft.ts` → `SkuMatrix.vue`
- 秒杀看板：`views/seckill/useBoard.ts`（怎么每秒刷新又不把后端压垮）→ `BoardView.vue`
