// 实测四：优惠计算。随机一万种购物车和优惠的组合，看三版各有多少单差钱
import { get, must, run, table } from './lib.mjs'

run(async () => {
  await must(get('/api/bench/price?count=2000'), '热身')
  const r = await must(get('/api/bench/price?count=10000'), '算一万单')
  const names = ['第一版 一堆判断，用小数', '第二版 每种优惠一个规则', '第三版 每笔优惠分到每件']
  table(`优惠计算：${r.count} 种随机组合（1 到 6 种商品，折扣、满减、券随机叠加）`,
    ['版本', '总价算错', '每件实付加起来不等于总价', '全退完和付的不一样', '没参加活动的被摊了优惠', '最多差几分'],
    r.rows.map((x, i) => [names[i], x.wrongTotal, x.wrongLines, x.wrongRefund, x.unfair, x.maxGap]))
})
