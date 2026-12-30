package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.common.Tx;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import com.wanxuan.shop.product.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 建场次、收场次。秒杀的货是从普通库存里划出来的，结束后没卖完的还回去，两边加起来永远等于总数 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillPlanner {
    private final SeckillEventMapper events;
    private final SeckillItemMapper items;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final StockService stock;
    private final SeckillCache cache;
    private final TransactionTemplate tx;

    public record ItemReq(long skuId, int price, int total) {
    }

    public long create(String name, LocalDateTime startAt, LocalDateTime endAt, List<ItemReq> list) {
        if (name == null || name.isBlank() || name.length() > 30) throw new BizException("场次名字 1 到 30 个字");
        if (startAt == null || endAt == null || !startAt.isBefore(endAt)) throw new BizException("结束时间要比开始时间晚");
        if (!endAt.isAfter(Times.now())) throw new BizException("结束时间已经过了");
        if (list == null || list.isEmpty() || list.size() > 50) throw new BizException("一场放 1 到 50 种商品");
        List<Long> itemIds = new ArrayList<>();
        Long eventId = tx.execute(s -> {
            SeckillEvent e = new SeckillEvent();
            e.setName(name.trim());
            e.setStartAt(startAt);
            e.setEndAt(endAt);
            e.setSettled(false);
            events.insert(e);
            list.stream().sorted(Comparator.comparing(ItemReq::skuId)).forEach(r -> itemIds.add(insert(e, r)));
            return e.getId();
        });
        itemIds.forEach(cache::warm);
        return eventId;
    }

    private long insert(SeckillEvent e, ItemReq r) {
        Sku sku = skus.selectById(r.skuId());
        if (sku == null) throw new BizException("有规格不存在");
        Product p = products.selectById(sku.getProductId());
        if (r.price() < 1 || r.price() >= sku.getPrice()) throw new BizException("“" + p.getTitle() + "”的秒杀价要比原价低");
        if (r.total() < 1) throw new BizException("件数至少 1 件");
        stock.take(sku.getId(), r.total(), "秒杀划走", "场次" + e.getId(), p.getTitle());
        SeckillItem item = new SeckillItem();
        item.setEventId(e.getId());
        item.setProductId(sku.getProductId());
        item.setSkuId(sku.getId());
        item.setPrice(r.price());
        item.setTotal(r.total());
        item.setStock(r.total());
        items.insert(item);
        return item.getId();
    }

    public void remove(long eventId) {
        SeckillEvent e = events.selectById(eventId);
        if (e == null) throw new BizException("没有这一场");
        if (!Times.now().isBefore(e.getStartAt())) throw new BizException("已经开始的场次不能删");
        tx.executeWithoutResult(s -> {
            // 上面判断的时候还没开始，走到这里可能刚好开始了，已经有人抢到手。有一件被抢走就不能删
            if (giveBackAll(e)) throw new BizException("已经有人抢到了，这一场不能删");
            events.deleteById(eventId);
            items.delete(Wrappers.<SeckillItem>lambdaQuery().eq(SeckillItem::getEventId, eventId));
        });
    }

    /** 结束很久、没付款的单也都关掉以后，把没卖完的还给普通库存 */
    public void settle(int holdSeconds) {
        for (SeckillEvent e : events.selectList(Wrappers.<SeckillEvent>lambdaQuery().eq(SeckillEvent::getSettled, false)
                .lt(SeckillEvent::getEndAt, Times.now().minusSeconds(holdSeconds + 60L)))) {
            tx.executeWithoutResult(s -> {
                if (events.markSettled(e.getId()) == 1) giveBackAll(e);
            });
            log.info("秒杀场次 {} 收场，没卖完的已还给普通库存", e.getName());
        }
    }

    /** 把每种商品剩下的还给普通库存。返回 true 表示有的已经卖出去过 */
    private boolean giveBackAll(SeckillEvent e) {
        boolean sold = false;
        List<SeckillItem> rows = items.selectList(Wrappers.<SeckillItem>lambdaQuery().eq(SeckillItem::getEventId, e.getId())
                .orderByAsc(SeckillItem::getSkuId));
        for (SeckillItem i : rows) {
            // 锁住再读剩几件。不锁的话，读完到清零之间刚好有人关单还回来一件，那一件就丢了
            SeckillItem locked = items.lock(i.getId());
            if (locked == null) throw new BizException("这一场刚刚被删掉了");
            int left = locked.getStock();
            if (left < i.getTotal()) sold = true;
            if (left > 0) {
                items.clear(i.getId());
                stock.giveBack(i.getSkuId(), left, "秒杀还回", "场次" + e.getId());
            }
            Tx.afterCommit(() -> cache.forget(i.getId()));
        }
        return sold;
    }
}
