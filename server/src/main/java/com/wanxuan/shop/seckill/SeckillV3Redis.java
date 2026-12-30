package com.wanxuan.shop.seckill;

import com.wanxuan.shop.common.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 第三版：先在 Redis 里扣，扣到的才排队去写订单，扣不到的当场就知道，一条 SQL 都不发。
 * Redis 里的数只是挡在前面的闸门，真正写订单时数据库还会带着条件再减一次，两边对不上时以数据库为准。
 */
@Component
@RequiredArgsConstructor
public class SeckillV3Redis implements SeckillStrategy {
    private final SeckillCache cache;

    @Override
    public int version() {
        return 3;
    }

    @Override
    public SeckillResult buy(BuyCmd cmd) {
        long r = cache.grab(cmd);
        if (r == -2) {
            cache.warm(cmd.itemId());
            r = cache.grab(cmd);
        }
        if (r == 1) return SeckillResult.queuing(cmd.token());
        if (r == 0) return SeckillResult.failed(cmd.token(), "抢完了");
        if (r == -2) throw new BizException("活动还没准备好，请再试一次");
        // 同一次点击因为网络重试又来了一遍，把第一遍的结果给他；还在排队的也查得到，让他接着等
        SeckillResult old = cache.result(cmd.token());
        return old != null ? old : SeckillResult.failed(cmd.token(), "你已经抢过了，每人限一件，去订单里看看");
    }
}
