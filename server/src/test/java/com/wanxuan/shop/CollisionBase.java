package com.wanxuan.shop;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.bench.BenchData;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.coupon.CouponService;
import com.wanxuan.shop.coupon.UserCouponMapper;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderCloser;
import com.wanxuan.shop.order.OrderItemMapper;
import com.wanxuan.shop.order.OrderMapper;
import com.wanxuan.shop.order.OrderService;
import com.wanxuan.shop.order.RefundService;
import com.wanxuan.shop.pay.PayService;
import com.wanxuan.shop.pay.PaySigner;
import com.wanxuan.shop.pay.Payment;
import com.wanxuan.shop.pay.PaymentMapper;
import com.wanxuan.shop.price.PriceService;
import com.wanxuan.shop.product.SkuMapper;
import com.wanxuan.shop.product.StockLogMapper;
import com.wanxuan.shop.seckill.BuyCmd;
import com.wanxuan.shop.seckill.SeckillCache;
import com.wanxuan.shop.seckill.SeckillItemMapper;
import com.wanxuan.shop.seckill.SeckillReconciler;
import com.wanxuan.shop.seckill.SeckillRecord;
import com.wanxuan.shop.seckill.SeckillRecordMapper;
import com.wanxuan.shop.seckill.SeckillResult;
import com.wanxuan.shop.seckill.SeckillService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 几件事撞在同一瞬间时，货和钱还对不对。需要 MySQL 和 Redis 开着，用的是单独的测试库。
 * 每个测试都是：布置现场 → 用一道闸门让所有线程同时开始 → 查最后的数据，不看过程。
 * 这里放布置现场的小工具，测试本身在两个子类里：普通订单、秒杀。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
abstract class CollisionBase {
    @Autowired AppProps props;
    @Autowired BenchData data;
    @Autowired OrderService orderService;
    @Autowired OrderMapper orders;
    @Autowired OrderItemMapper items;
    @Autowired OrderCloser closer;
    @Autowired RefundService refunds;
    @Autowired PayService payService;
    @Autowired PaySigner signer;
    @Autowired PaymentMapper payments;
    @Autowired CouponService coupons;
    @Autowired UserCouponMapper userCoupons;
    @Autowired SkuMapper skus;
    @Autowired StockLogMapper stockLogs;
    @Autowired SeckillService seckill;
    @Autowired SeckillItemMapper seckillItems;
    @Autowired SeckillRecordMapper records;
    @Autowired SeckillCache cache;
    @Autowired SeckillReconciler reconciler;
    @Autowired JdbcTemplate jdbc;
    protected List<BenchData.BenchUser> users;

    @BeforeEach
    void 准备() {
        for (var m : List.of(props.getSeckill(), props.getPrice(), props.getOrder(), props.getSpec())) m.setVersion(3);
        jdbc.update("INSERT IGNORE INTO category (id, parent_id, name, art, sort) VALUES (1, 0, '服饰', 'dress', 1), (11, 1, '连衣裙', 'dress', 11)");
        data.cleanup();
        users = data.users(60);
    }

    @AfterEach
    void 收拾() {
        data.cleanup();
    }

    // ---------- 小工具 ----------

    protected Order buy(int i, long skuId, int n, Long userCouponId, String requestId) {
        long userId = users.get(i).userId();
        return orderService.create(new OrderService.CreateCmd(userId, requestId, List.of(new PriceService.Want(skuId, n)), userCouponId,
                users.get(i).addressId(), "", false, null));
    }

    protected PayService.PayResult pay(Order o) {
        var bill = payService.create(o.getUserId(), o.getId());
        return payService.callback(bill.payNo(), "C" + bill.payNo(), bill.amount(), signer.sign(bill.payNo(), "C" + bill.payNo(), bill.amount()));
    }

    protected Payment paymentOf(Order o) {
        return payments.selectOne(Wrappers.<Payment>lambdaQuery().eq(Payment::getOrderId, o.getId()));
    }

    /** 所有任务卡在同一道闸门前，一起放行。业务上走不通是正常结局，别的异常算测试失败 */
    protected void together(List<Runnable> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch gate = new CountDownLatch(1);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
        Collections.shuffle(tasks);
        for (Runnable task : tasks) {
            pool.submit(() -> {
                try {
                    gate.await();
                    task.run();
                } catch (BizException e) {
                    // 比如“库存不够了”，说明别人抢先一步
                } catch (Throwable e) {
                    errors.add(e);
                }
            });
        }
        gate.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
        assertThat(errors).isEmpty();
    }

    protected SeckillResult grab(BenchData.BenchItem item, int i, String requestId) {
        BuyCmd cmd = new BuyCmd(item.itemId(), users.get(i).userId(), requestId, users.get(i).addressId());
        SeckillResult r = seckill.buy(cmd);
        long end = System.currentTimeMillis() + 10_000;
        while ("QUEUING".equals(r.state()) && System.currentTimeMillis() < end) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            r = seckill.result(cmd.userId(), r.token());
        }
        return r;
    }

    protected long sold(BenchData.BenchItem item) {
        return records.selectCount(Wrappers.<SeckillRecord>lambdaQuery().eq(SeckillRecord::getItemId, item.itemId()));
    }
}
