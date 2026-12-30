package com.wanxuan.shop.boot;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import com.wanxuan.shop.seckill.SeckillEvent;
import com.wanxuan.shop.seckill.SeckillEventMapper;
import com.wanxuan.shop.seckill.SeckillPlanner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;

/** 让演示随时有秒杀可看：保证总有一场正在抢、一场马上开始，结束的自动收场 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillDemo {
    private final AppProps props;
    private final SeckillEventMapper events;
    private final SeckillPlanner planner;
    private final SkuMapper skus;
    private volatile boolean ready = false;

    void start() {
        ready = true;
        try {
            keep();
        } catch (Exception e) {
            // 摆不出秒杀场次不影响别的功能，不能因为它整个程序都说“没准备好”
            log.warn("这次没摆出秒杀场次，一分钟后再试：{}", e.getMessage());
        }
    }

    /** 启动时和定时任务可能同时进来，都看到“没有场次”就会摆出两场一样的，所以要排队 */
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public synchronized void keep() {
        if (!ready) return;
        planner.settle(props.getSeckillHoldSeconds());
        LocalDateTime now = Times.now();
        LocalDateTime hour = now.truncatedTo(ChronoUnit.HOURS);
        if (count(now) == 0) create(hour.getHour() + " 点场", hour, hour.plusHours(2));
        LocalDateTime next = events.selectList(Wrappers.<SeckillEvent>lambdaQuery().gt(SeckillEvent::getEndAt, now)).stream()
                .map(SeckillEvent::getEndAt).max(LocalDateTime::compareTo).orElse(hour.plusHours(2));
        boolean hasNext = events.selectCount(Wrappers.<SeckillEvent>lambdaQuery().gt(SeckillEvent::getStartAt, now)) > 0;
        if (!hasNext) create(next.getHour() + " 点场", next, next.plusHours(2));
    }

    private long count(LocalDateTime now) {
        return events.selectCount(Wrappers.<SeckillEvent>lambdaQuery().le(SeckillEvent::getStartAt, now).gt(SeckillEvent::getEndAt, now));
    }

    /** 每场挑 6 件库存多的，五折上下 */
    private void create(String name, LocalDateTime start, LocalDateTime end) {
        Random r = new Random(start.toLocalDate().toEpochDay() * 24 + start.getHour());
        long from = 1 + r.nextInt(20000);
        List<Sku> list = skus.selectList(Wrappers.<Sku>lambdaQuery().ge(Sku::getId, from).ge(Sku::getStock, 150)
                .eq(Sku::getStatus, "ON").ge(Sku::getPrice, 200).apply("product_id IN (SELECT id FROM product WHERE status = 'ON')")
                .apply("id % 37 = {0}", r.nextInt(37)).orderByAsc(Sku::getId).last("LIMIT 6"));
        if (list.isEmpty()) return;
        planner.create(name, start, end, list.stream().map(s ->
                new SeckillPlanner.ItemReq(s.getId(), Math.max(100, s.getPrice() * (45 + r.nextInt(20)) / 100 / 100 * 100), 20 + r.nextInt(80))).toList());
    }
}
