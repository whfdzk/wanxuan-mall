package com.wanxuan.shop;

import com.wanxuan.shop.bench.BenchData;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.RedisKeys;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.order.OrderCloser;
import com.wanxuan.shop.seckill.SeckillPlanner;
import com.wanxuan.shop.seckill.SeckillResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 秒杀撞在一起：抢最后几件、连点、关单、收场、对账、处理到一半挂了 */
class SeckillCollisionTest extends CollisionBase {
    @Test
    void 六十人抢二十件_第二版和第三版都正好卖完() throws Exception {
        for (int version : new int[]{2, 3}) {
            props.getSeckill().setVersion(version);
            BenchData.BenchItem item = data.seckill(20);
            AtomicInteger ok = new AtomicInteger();
            List<Runnable> tasks = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                int n = i;
                tasks.add(() -> {
                    if ("DONE".equals(grab(item, n, "k" + version + "-" + n).state())) ok.incrementAndGet();
                });
            }
            together(tasks);
            assertThat(ok.get()).isEqualTo(20);
            assertThat(sold(item)).isEqualTo(20);
            assertThat(seckillItems.selectById(item.itemId()).getStock()).isZero();
        }
        assertThat(props.getSeckill().getVersion()).isEqualTo(3);
    }

    @Test
    void 一个人连点十次_只能抢到一件() throws Exception {
        for (int version : new int[]{2, 3}) {
            props.getSeckill().setVersion(version);
            BenchData.BenchItem item = data.seckill(20);
            List<Runnable> tasks = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                int n = i;
                tasks.add(() -> grab(item, 0, "d" + version + "-" + n));
            }
            together(tasks);
            assertThat(sold(item)).isEqualTo(1);
            assertThat(seckillItems.selectById(item.itemId()).getStock()).isEqualTo(19);
        }
    }

    @Test
    void 秒杀单没付款关掉_货还回去_这个人还能再抢() {
        BenchData.BenchItem item = data.seckill(1);
        SeckillResult first = grab(item, 0, "x1");
        assertThat(first.state()).isEqualTo("DONE");
        assertThat(grab(item, 1, "x2").state()).isEqualTo("FAILED");
        closer.closeIfUnpaid(first.orderId(), "超时");
        assertThat(cache.stock(item.itemId())).isEqualTo(1);
        assertThat(grab(item, 0, "x3").state()).isEqualTo("DONE");
    }

    @Test
    void Redis的数被改多了_不会超卖_对账能改回来() throws Exception {
        BenchData.BenchItem item = data.seckill(5);
        jdbc.update("UPDATE seckill_item SET stock = 3 WHERE id = ?", item.itemId());
        assertThat(reconciler.check(item.itemId(), true).after()).isEqualTo(3);
        // 再故意弄多一件，并且不对账，直接让 10 个人来抢
        jdbc.update("UPDATE seckill_item SET stock = 2 WHERE id = ?", item.itemId());
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int n = i;
            tasks.add(() -> grab(item, n, "z" + n));
        }
        together(tasks);
        assertThat(sold(item)).isEqualTo(2);
        assertThat(seckillItems.selectById(item.itemId()).getStock()).isZero();
    }

    // ---------- 后来补的 ----------

    @Autowired StringRedisTemplate redis;
    @Autowired RedisKeys keys;
    @Autowired SeckillPlanner planner;

    /** 假装程序在“订单写进数据库了”之后、“确认消息”之前挂了：同一条消息又来一遍 */
    private void redeliver(BenchData.BenchItem item, int i, String requestId) throws Exception {
        redis.opsForStream().add(keys.seckillStream(), Map.of("itemId", "" + item.itemId(), "userId", "" + users.get(i).userId(),
                "requestId", requestId, "addressId", "" + users.get(i).addressId()));
        for (int n = 0; n < 200 && redis.opsForStream().size(keys.seckillStream()) > 0; n++) Thread.sleep(20);
    }

    @Test
    void 最后一件已经下单_消息又来一遍_还是抢到_货不会多出一件() throws Exception {
        BenchData.BenchItem item = data.seckill(1);
        SeckillResult first = grab(item, 0, "again");
        assertThat(first.state()).isEqualTo("DONE");
        redeliver(item, 0, "again");
        SeckillResult now = seckill.result(users.get(0).userId(), first.token());
        assertThat(now.state()).isEqualTo("DONE");
        assertThat(now.orderId()).isEqualTo(first.orderId());
        assertThat(cache.stock(item.itemId())).isZero();
        assertThat(sold(item)).isEqualTo(1);
    }

    @Test
    void 消息又来一遍时他把地址删了_还是抢到() throws Exception {
        BenchData.BenchItem item = data.seckill(5);
        SeckillResult first = grab(item, 0, "moved");
        jdbc.update("DELETE FROM address WHERE id = ?", users.get(0).addressId());
        redeliver(item, 0, "moved");
        assertThat(seckill.result(users.get(0).userId(), first.token()).orderId()).isEqualTo(first.orderId());
        assertThat(cache.stock(item.itemId())).isEqualTo(4);
    }

    @Test
    void 有人先占了一样的请求号_抢到的人照样能下单() {
        BenchData.BenchItem item = data.seckill(5);
        long skuId = data.product(10).skuId();
        buy(1, skuId, 1, null, users.get(0).userId() + "-" + item.itemId() + "-mine");
        assertThat(grab(item, 0, "mine").state()).isEqualTo("DONE");
    }

    private void endLongAgo(BenchData.BenchItem item) {
        jdbc.update("UPDATE seckill_event SET end_at = ? WHERE id = ?", Times.now().minusHours(1), seckillItems.selectById(item.itemId()).getEventId());
    }

    @Test
    void 收场以后才关掉的单_货要还到普通库存() {
        BenchData.BenchItem item = data.seckill(5);
        SeckillResult r = grab(item, 0, "late");
        endLongAgo(item);
        planner.settle(0);
        assertThat(skus.selectById(item.skuId()).getStock()).isEqualTo(4);
        assertThat(closer.closeIfUnpaid(r.orderId(), "超时")).isTrue();
        assertThat(skus.selectById(item.skuId()).getStock()).isEqualTo(5);
        assertThat(seckillItems.selectById(item.itemId()).getStock()).isZero();
    }

    @Test
    void 收场和关单撞在一起_一件都不少() throws Exception {
        for (int round = 0; round < 3; round++) {
            BenchData.BenchItem item = data.seckill(60);
            List<Runnable> tasks = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                long orderId = grab(item, i, "end" + round + "-" + i).orderId();
                tasks.add(() -> closer.closeIfUnpaid(orderId, "超时"));
            }
            endLongAgo(item);
            for (int i = 0; i < 3; i++) tasks.add(() -> planner.settle(0));
            together(tasks);
            assertThat(skus.selectById(item.skuId()).getStock()).isEqualTo(60);
            assertThat(seckillItems.selectById(item.itemId()).getStock()).isZero();
        }
    }

    @Test
    void 删场次时刚好有人抢到_不许删_货一件不少() {
        long skuId = data.product(10).skuId();
        long eventId = planner.create("实测专用", Times.now().plusHours(1), Times.now().plusHours(2), List.of(new SeckillPlanner.ItemReq(skuId, 990, 5)));
        long itemId = jdbc.queryForObject("SELECT id FROM seckill_item WHERE event_id = ?", Long.class, eventId);
        // 开场那一瞬间：判断“还没开始”通过了，删之前有人抢走一件
        seckillItems.takeOne(itemId);
        assertThatThrownBy(() -> planner.remove(eventId)).isInstanceOf(BizException.class);
        assertThat(seckillItems.selectById(itemId).getStock()).isEqualTo(4);
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(5);
    }

    @Test
    void 没有这场数据时_关单不会凭空造出一件() {
        BenchData.BenchItem item = data.seckill(5);
        SeckillResult r = grab(item, 0, "lost");
        cache.forget(item.itemId());
        closer.closeIfUnpaid(r.orderId(), "超时");
        assertThat(cache.stock(item.itemId())).isNull();
        // 下一个人来抢时重新放进去，数和数据库一样
        assertThat(grab(item, 1, "next").state()).isEqualTo("DONE");
        assertThat(cache.stock(item.itemId())).isEqualTo(4);
    }

    @Test
    void 关单时没来得及改Redis_对账以后这个人还能再抢() {
        BenchData.BenchItem item = data.seckill(5);
        SeckillResult r = grab(item, 0, "half");
        // 假装数据库提交以后、改 Redis 之前程序挂了：直接改库，不经过 OrderCloser
        jdbc.update("UPDATE orders SET status = 'CLOSED' WHERE id = ?", r.orderId());
        jdbc.update("DELETE FROM seckill_record WHERE order_id = ?", r.orderId());
        seckillItems.giveBackOne(item.itemId());
        assertThat(reconciler.check(item.itemId(), true).after()).isEqualTo(5);
        assertThat(grab(item, 0, "half2").state()).isEqualTo("DONE");
    }
}
