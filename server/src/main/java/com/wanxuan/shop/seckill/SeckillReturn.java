package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Tx;
import com.wanxuan.shop.product.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 秒杀单没付款关掉了：这一件放回去给别人抢，这个人也能再抢。在关单的事务里调 */
@Component
@RequiredArgsConstructor
public class SeckillReturn {
    private final SeckillRecordMapper records;
    private final SeckillItemMapper items;
    private final SeckillEventMapper events;
    private final StockService stock;
    private final SeckillCache cache;

    public void onClosed(long orderId, long userId) {
        SeckillRecord record = records.selectOne(Wrappers.<SeckillRecord>lambdaQuery().eq(SeckillRecord::getOrderId, orderId));
        if (record == null || records.deleteById(record.getId()) == 0) return;
        // 先锁住秒杀商品这一行，再看收没收场。收场也要先锁它，所以这里看到的不会过时
        SeckillItem item = items.lock(record.getItemId());
        SeckillEvent event = events.selectById(item.getEventId());
        if (Boolean.TRUE.equals(event.getSettled())) {
            // 已经收场，没卖完的都还给普通库存了。这一件来晚了，直接还到普通库存，放回秒杀里就再也没人管它
            stock.giveBack(item.getSkuId(), 1, "秒杀还回", "场次" + event.getId());
            return;
        }
        items.giveBackOne(item.getId());
        // 数据库提交成功了才动 Redis。万一这一步丢了，Redis 少一件，下一轮对账会补上
        Tx.afterCommit(() -> cache.giveBack(record.getItemId(), userId));
    }
}
