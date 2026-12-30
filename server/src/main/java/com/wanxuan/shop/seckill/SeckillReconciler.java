package com.wanxuan.shop.seckill;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 秒杀对账：Redis 里剩几件，应该和数据库里剩几件一样。
 * 不一样的原因有：程序刚好在两步之间挂了、Redis 重启丢了数据、有人手工改了数据库。
 * 少了会有货卖不出去，多了会让人白排队，都以数据库为准补回来。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillReconciler {
    private final AppProps props;
    private final SeckillEventMapper events;
    private final SeckillItemMapper items;
    private final SeckillCache cache;
    /** 上一轮看到的差额。连着两轮差得一样才动手，免得把“刚关单、正在还”的那一下当成错账 */
    private final Map<Long, Integer> lastDiff = new ConcurrentHashMap<>();

    public record Report(Integer before, Integer after, boolean fixed, String text) {
    }

    @Scheduled(fixedDelay = 5000, initialDelay = 15_000)
    public void running() {
        // 前两版不用 Redis，那边的数不会跟着变，不用对
        if (props.getSeckill().getVersion() < 3) return;
        List<SeckillEvent> list = events.selectList(Wrappers.<SeckillEvent>lambdaQuery()
                .le(SeckillEvent::getStartAt, Times.now()).gt(SeckillEvent::getEndAt, Times.now()));
        for (SeckillEvent e : list) {
            items.selectList(Wrappers.<SeckillItem>lambdaQuery().eq(SeckillItem::getEventId, e.getId()))
                    .forEach(i -> check(i.getId(), false));
        }
    }

    /** @param now 管理员点了按钮，不用等两轮 */
    public Report check(long itemId, boolean now) {
        Integer inRedis = cache.stock(itemId);
        if (inRedis == null) return new Report(null, null, false, "Redis 里还没有这件的数据，第一个人来抢时会自动放进去");
        int waiting = cache.pending(itemId);
        if (waiting > 0) return new Report(inRedis, inRedis, false, "还有 " + waiting + " 单正在写，等写完再对");
        int inDb = items.selectById(itemId).getStock();
        int diff = inDb - inRedis;
        if (diff == 0) {
            lastDiff.remove(itemId);
            return new Report(inRedis, inRedis, false, "两边都是 " + inDb + " 件，对得上");
        }
        if (!now && !Integer.valueOf(diff).equals(lastDiff.put(itemId, diff))) {
            return new Report(inRedis, inRedis, false, "差 " + diff + " 件，下一轮还这样就补");
        }
        boolean fixed = cache.fix(itemId, inRedis, inDb);
        if (fixed) {
            lastDiff.remove(itemId);
            log.warn("秒杀商品 {}：Redis {} 件，数据库 {} 件，已按数据库改过来", itemId, inRedis, inDb);
        }
        return new Report(inRedis, fixed ? inDb : inRedis, fixed, fixed ? "Redis 从 " + inRedis + " 改成 " + inDb : "数字刚刚又变了，稍后再对");
    }
}
