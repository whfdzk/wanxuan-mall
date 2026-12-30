package com.wanxuan.shop;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.coupon.UserCoupon;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderItem;
import com.wanxuan.shop.order.OrderService;
import com.wanxuan.shop.order.OrderStatus;
import com.wanxuan.shop.order.RefundService;
import com.wanxuan.shop.pay.Payment;
import com.wanxuan.shop.price.PriceService;
import com.wanxuan.shop.product.StockLog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import static org.assertj.core.api.Assertions.assertThat;

/** 普通订单撞在一起：付款、关单、退款、用券、连点 */
class CollisionTest extends CollisionBase {
    @Test
    void 付款和超时关单撞上_要么有货要么退钱_库存一件不差() throws Exception {
        long skuId = data.product(100).skuId();
        List<Order> list = new ArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Order o = buy(i, skuId, 1, null, "p" + skuId + "-" + i);
            var bill = payService.create(o.getUserId(), o.getId());
            list.add(o);
            tasks.add(() -> payService.callback(bill.payNo(), "C", bill.amount(), signer.sign(bill.payNo(), "C", bill.amount())));
            tasks.add(() -> closer.closeIfUnpaid(o.getId(), "超时"));
        }
        together(tasks);
        int paid = 0;
        for (Order o : list) {
            OrderStatus status = orders.selectById(o.getId()).getStatus();
            assertThat(status + paymentOf(o).getStatus()).isIn("PAIDSUCCESS", "CLOSEDREFUNDED");
            if (status == OrderStatus.PAID) paid++;
        }
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(100 - paid);
        int logged = stockLogs.selectList(Wrappers.<StockLog>lambdaQuery().eq(StockLog::getSkuId, skuId)).stream().mapToInt(StockLog::getDelta).sum();
        assertThat(logged).isEqualTo(-paid);
    }

    @Test
    void 五十个人买最后十件_正好卖出十件() throws Exception {
        long skuId = data.product(10).skuId();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            int n = i;
            tasks.add(() -> buy(n, skuId, 1, null, "s" + skuId + "-" + n));
        }
        together(tasks);
        assertThat(skus.selectById(skuId).getStock()).isZero();
        assertThat(items.selectCount(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getSkuId, skuId))).isEqualTo(10);
    }

    @Test
    void 同一张券在十个页面一起用_只有一单用上_关单后券还回来() throws Exception {
        long skuId = data.product(100).skuId();
        coupons.claim(users.get(0).userId(), 1);
        long couponId = userCoupons.selectOne(Wrappers.<UserCoupon>lambdaQuery().eq(UserCoupon::getUserId, users.get(0).userId())).getId();
        AtomicInteger ok = new AtomicInteger();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int n = i;
            tasks.add(() -> {
                buy(0, skuId, 1, couponId, "c" + skuId + "-" + n);
                ok.incrementAndGet();
            });
        }
        together(tasks);
        assertThat(ok.get()).isEqualTo(1);
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(99);
        Order o = orders.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getUserId, users.get(0).userId()));
        assertThat(closer.closeIfUnpaid(o.getId(), "测试")).isTrue();
        assertThat(userCoupons.selectById(couponId).getStatus()).isEqualTo("UNUSED");
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(100);
    }

    @Test
    void 同一次点击发了十遍_只有一单() throws Exception {
        long skuId = data.product(100).skuId();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) tasks.add(() -> buy(0, skuId, 1, null, "same" + skuId));
        together(tasks);
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(99);
    }

    @Test
    void 五件一起点八次各退一件_最多退五件_钱正好退完() throws Exception {
        long skuId = data.product(100).skuId();
        Order o = buy(0, skuId, 5, null, "r" + skuId);
        assertThat(pay(o).success()).isTrue();
        long itemId = items.selectOne(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, o.getId())).getId();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) tasks.add(() -> refunds.refund(o.getId(), List.of(new RefundService.Want(itemId, 1)), "用户"));
        together(tasks);
        Order after = orders.selectById(o.getId());
        assertThat(after.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(after.getRefunded()).isEqualTo(o.getPayAmount());
        assertThat(paymentOf(o).getRefunded()).isEqualTo(o.getPayAmount());
        assertThat(skus.selectById(skuId).getStock()).isEqualTo(100);
    }

    // ---------- 后来补的 ----------

    @Test
    void 同一次点击发了十遍_货和券都只有一份_十遍拿到的都是同一单() throws Exception {
        for (int round = 0; round < 20; round++) {
            int who = round;
            long skuId = data.product(1).skuId(), userId = users.get(who).userId();
            coupons.claim(userId, 1);
            long couponId = userCoupons.selectOne(Wrappers.<UserCoupon>lambdaQuery().eq(UserCoupon::getUserId, userId)).getId();
            Set<Long> ids = ConcurrentHashMap.newKeySet();
            AtomicInteger answered = new AtomicInteger();
            List<Runnable> tasks = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                int wait = i;
                tasks.add(() -> {
                    // 错开几毫秒：有的在第一遍提交前来，有的在提交后来
                    LockSupport.parkNanos(wait * 2_000_000L);
                    ids.add(buy(who, skuId, 1, couponId, "last" + skuId).getId());
                    answered.incrementAndGet();
                });
            }
            together(tasks);
            // 第一遍已经下单成功，后面九遍不能说“库存不够了”“券用过了”
            assertThat(answered.get()).isEqualTo(10);
            assertThat(ids).hasSize(1);
        }
    }

    @Test
    void 两个人的请求号碰巧一样_各下各的单() {
        long skuId = data.product(100).skuId();
        Order a = buy(0, skuId, 1, null, "same-id"), b = buy(1, skuId, 1, null, "same-id");
        assertThat(a.getId()).isNotEqualTo(b.getId());
        assertThat(b.getUserId()).isEqualTo(users.get(1).userId());
    }

    @Test
    void 连点付款_一个订单只有一张支付单() throws Exception {
        long skuId = data.product(100).skuId();
        Order o = buy(0, skuId, 1, null, "bill" + skuId);
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) tasks.add(() -> payService.create(o.getUserId(), o.getId()));
        together(tasks);
        assertThat(payments.selectCount(Wrappers.<Payment>lambdaQuery().eq(Payment::getOrderId, o.getId()))).isEqualTo(1);
    }

    @Test
    void 同一单付了两笔钱_退回多付的那一笔_第一笔不动() {
        long skuId = data.product(100).skuId();
        Order o = buy(0, skuId, 1, null, "twice" + skuId);
        var bill = payService.create(o.getUserId(), o.getId());
        // 以前留下的第二张支付单，或者用户在两个支付软件里各付了一次
        Payment second = paymentOf(o);
        second.setId(null);
        second.setPayNo(second.getPayNo() + "B");
        payments.insert(second);
        assertThat(payService.callback(bill.payNo(), "C1", bill.amount(), signer.sign(bill.payNo(), "C1", bill.amount())).success()).isTrue();
        String sign = signer.sign(second.getPayNo(), "C2", bill.amount());
        assertThat(payService.callback(second.getPayNo(), "C2", bill.amount(), sign).success()).isFalse();
        // 渠道把第二笔的回调又发了一遍，说法要一样，也不能再退一次
        assertThat(payService.callback(second.getPayNo(), "C2", bill.amount(), sign).success()).isFalse();
        List<Payment> list = payments.selectList(Wrappers.<Payment>lambdaQuery().eq(Payment::getOrderId, o.getId()).orderByAsc(Payment::getId));
        assertThat(list).extracting(Payment::getRefunded).containsExactly(0, bill.amount());
        assertThat(orders.selectById(o.getId()).getStatus()).isEqualTo(OrderStatus.PAID);
        // 第一笔还能正常退款
        long itemId = items.selectOne(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, o.getId())).getId();
        assertThat(refunds.refund(o.getId(), List.of(new RefundService.Want(itemId, 1)), "用户").amount()).isEqualTo(bill.amount());
    }

    @Test
    void 两种商品先后顺序相反的订单同时付款_不会互相卡死() throws Exception {
        long a = data.product(500).skuId(), b = data.product(500).skuId();
        List<Runnable> tasks = new ArrayList<>();
        AtomicInteger ok = new AtomicInteger();
        for (int i = 0; i < 40; i++) {
            var wants = i % 2 == 0 ? List.of(new PriceService.Want(a, 1), new PriceService.Want(b, 1)) : List.of(new PriceService.Want(b, 1), new PriceService.Want(a, 1));
            Order o = orderService.create(new OrderService.CreateCmd(users.get(i).userId(), "cross" + a + "-" + i, wants, null, users.get(i).addressId(), "", false, null));
            var bill = payService.create(o.getUserId(), o.getId());
            tasks.add(() -> {
                if (payService.callback(bill.payNo(), "C", bill.amount(), signer.sign(bill.payNo(), "C", bill.amount())).success()) ok.incrementAndGet();
            });
        }
        together(tasks);
        assertThat(ok.get()).isEqualTo(40);
        assertThat(skus.selectById(a).getSold()).isEqualTo(40);
    }

    @Test
    void 有一行被优惠减到零元_先退付了钱的那行_零元的也还能退() {
        long a = data.product(10).skuId(), b = data.product(10).skuId();
        jdbc.update("UPDATE sku SET price = 100 WHERE id IN (?, ?)", a, b);
        long userId = users.get(0).userId();
        coupons.claim(userId, 1);
        long couponId = userCoupons.selectOne(Wrappers.<UserCoupon>lambdaQuery().eq(UserCoupon::getUserId, userId)).getId();
        Order o = orderService.create(new OrderService.CreateCmd(userId, "zero" + a, List.of(new PriceService.Want(a, 1), new PriceService.Want(b, 1)),
                couponId, users.get(0).addressId(), "", false, null));
        assertThat(o.getPayAmount()).isEqualTo(1);
        assertThat(pay(o).success()).isTrue();
        List<OrderItem> rows = items.selectList(Wrappers.<OrderItem>lambdaQuery().eq(OrderItem::getOrderId, o.getId()).orderByDesc(OrderItem::getPayAmount));
        for (OrderItem row : rows) refunds.refund(o.getId(), List.of(new RefundService.Want(row.getId(), 1)), "用户");
        assertThat(orders.selectById(o.getId()).getStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(paymentOf(o).getRefunded()).isEqualTo(1);
    }
}
