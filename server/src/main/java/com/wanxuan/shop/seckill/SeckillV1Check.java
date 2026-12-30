package com.wanxuan.shop.seckill;

import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 第一版：先查库存，大于 0 就减一再写回去。
 * 一百个人同时查到“还剩 1 件”，一百个人都减成 0，一百个人都下单成功。留着它是为了让大家亲眼看到超卖。
 */
@Component
@RequiredArgsConstructor
public class SeckillV1Check implements SeckillStrategy {
    private final SeckillItemMapper items;
    private final SeckillOrderWriter writer;
    private final OrderService orderService;
    private final TransactionTemplate tx;

    @Override
    public int version() {
        return 1;
    }

    @Override
    public SeckillResult buy(BuyCmd cmd) {
        try {
            return tx.execute(s -> {
                SeckillItem item = items.selectById(cmd.itemId());
                if (item.getStock() <= 0) return SeckillResult.failed(cmd.token(), "抢完了");
                items.overwrite(item.getId(), item.getStock() - 1);
                Order order = writer.write(cmd, item);
                return SeckillResult.done(cmd.token(), order.getId());
            });
        } catch (DuplicateKeyException e) {
            // 同一次点击因为网络重试又来了一遍，把第一遍的订单给他
            Order old = orderService.findByRequest(cmd.token());
            return old != null ? SeckillResult.done(cmd.token(), old.getId()) : SeckillResult.failed(cmd.token(), "你已经抢到过了，每人限一件");
        }
    }
}
