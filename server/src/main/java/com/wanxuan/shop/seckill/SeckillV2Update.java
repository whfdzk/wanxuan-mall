package com.wanxuan.shop.seckill;

import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 第二版：一条语句带着条件减，影响 0 行就是抢完了。绝不会超卖。
 * 问题在扛不住：几千个人都要去改数据库里的同一行，只能一个一个排着队改，没抢到的人也占着数据库连接。
 */
@Component
@RequiredArgsConstructor
public class SeckillV2Update implements SeckillStrategy {
    private final SeckillItemMapper items;
    private final SeckillOrderWriter writer;
    private final OrderService orderService;
    private final TransactionTemplate tx;

    @Override
    public int version() {
        return 2;
    }

    @Override
    public SeckillResult buy(BuyCmd cmd) {
        try {
            return tx.execute(s -> {
                if (items.takeOne(cmd.itemId()) == 0) return SeckillResult.failed(cmd.token(), "抢完了");
                Order order = writer.write(cmd, items.selectById(cmd.itemId()));
                return SeckillResult.done(cmd.token(), order.getId());
            });
        } catch (DuplicateKeyException e) {
            // 同一次点击因为网络重试又来了一遍，把第一遍的订单给他
            Order old = orderService.findByRequest(cmd.token());
            return old != null ? SeckillResult.done(cmd.token(), old.getId()) : SeckillResult.failed(cmd.token(), "你已经抢到过了，每人限一件");
        }
    }
}
