package com.wanxuan.shop.seckill;

/** 【主场 秒杀防超卖】抢一件怎么处理，三版各一个实现类，看 app.seckill.version */
public interface SeckillStrategy {
    int version();

    SeckillResult buy(BuyCmd cmd);
}
