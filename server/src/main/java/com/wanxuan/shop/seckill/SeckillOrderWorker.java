package com.wanxuan.shop.seckill;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.RedisKeys;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

/** 第三版的下单线程：从 Redis Stream 里一单一单取出来，写进数据库 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillOrderWorker {
    private static final int WORKERS = 2;
    private final StringRedisTemplate redis;
    private final RedisKeys keys;
    private final SeckillCache cache;
    private final SeckillItemMapper items;
    private final SeckillOrderWriter writer;
    private final OrderService orderService;
    private final TransactionTemplate tx;
    private volatile boolean running = true;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        createGroup();
        for (int i = 0; i < WORKERS; i++) {
            String name = "worker-" + i;
            Thread thread = new Thread(() -> loop(name), "seckill-" + name);
            thread.setDaemon(true);
            thread.start();
        }
    }

    private void loop(String name) {
        // 先读 "0"：上次处理到一半、还没确认的消息。都清完了再读 ">"：新消息
        boolean recovering = true;
        while (running) {
            try {
                List<MapRecord<String, Object, Object>> records = redis.opsForStream().read(
                        Consumer.from(SeckillCache.GROUP, name), StreamReadOptions.empty().count(20),
                        StreamOffset.create(keys.seckillStream(), recovering ? ReadOffset.from("0") : ReadOffset.lastConsumed()));
                if (records == null || records.isEmpty()) {
                    recovering = false;
                    Thread.sleep(20);
                    continue;
                }
                records.forEach(this::handle);
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                if (!running) return;
                log.warn("处理秒杀队伍时出错，一秒后再试：{}", e.getMessage());
                createGroup();
                // 这一批里已经取出来、还没确认的，读“新消息”是读不到的，要回头从 "0" 开始再清一遍
                recovering = true;
                pause();
            }
        }
    }

    private void handle(MapRecord<String, Object, Object> record) {
        Map<Object, Object> v = record.getValue();
        BuyCmd cmd = new BuyCmd(Long.parseLong((String) v.get("itemId")), Long.parseLong((String) v.get("userId")),
                (String) v.get("requestId"), Long.parseLong((String) v.get("addressId")));
        // 先写数据库，再在 finish 里一起记结果、确认消息。这两步中间挂了，消息会再来一遍，place 能认出这一单已经写过
        cache.finish(cmd, record.getId().getValue(), place(cmd));
    }

    private SeckillResult place(BuyCmd cmd) {
        try {
            return tx.execute(s -> {
                // 数据库是最后一道门：Redis 的数万一多了，到这里也减不下去
                // 减不下去也可能是同一条消息来了第二遍：最后一件正是他上一遍抢走的
                if (items.takeOne(cmd.itemId()) == 0) return placedBefore(cmd, "抢完了");
                Order order = writer.write(cmd, items.selectById(cmd.itemId()));
                return SeckillResult.done(cmd.token(), order.getId());
            });
        } catch (DuplicateKeyException e) {
            return placedBefore(cmd, "你已经抢到过了，每人限一件");
        } catch (BizException e) {
            // 比如地址不对。消息来第二遍时他可能刚好把地址删了，所以也要先查一下
            return placedBefore(cmd, e.getMessage());
        } catch (Exception e) {
            // 出错不等于没写进去：可能是提交成功了、回话的时候断了。所以要去查一遍，查到了就算抢到。
            // 要是数据库连不上，这里会再抛出去，消息不确认，等连上了重新处理，名额不会白白退掉
            SeckillResult result = placedBefore(cmd, "下单失败，请再抢一次");
            if (result.orderId() == null) log.error("秒杀下单出错，名额退回去：{}", cmd, e);
            return result;
        }
    }

    /** 这个凭证要是已经有订单了，就把那一单给他；没有才是真的没抢到 */
    private SeckillResult placedBefore(BuyCmd cmd, String reason) {
        Order old = orderService.findByRequest(cmd.token());
        return old != null ? SeckillResult.done(cmd.token(), old.getId()) : SeckillResult.failed(cmd.token(), reason);
    }

    private void createGroup() {
        try {
            redis.opsForStream().createGroup(keys.seckillStream(), ReadOffset.from("0"), SeckillCache.GROUP);
        } catch (Exception e) {
            log.debug("消费组已经在了");
        }
    }

    private void pause() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
    }
}
