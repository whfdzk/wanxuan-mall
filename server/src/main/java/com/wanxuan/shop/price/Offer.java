package com.wanxuan.shop.price;

import java.util.List;

/** 一种优惠。只有数据，怎么算在各版的计算器里 */
public sealed interface Offer {
    /** 打折后是多少，四舍五入到分。先转成 long 再乘，金额大了 int 会溢出成负数 */
    static int percent(int amount, int rate) {
        return (int) (((long) amount * rate + 50) / 100);
    }

    String name();

    Scope scope();

    /** 单品打折，rate 85 就是八五折 */
    record Discount(String name, Scope scope, int rate) implements Offer {
    }

    /** 满减，可以有几档，够哪档用哪档 */
    record FullCut(String name, Scope scope, List<Tier> tiers) implements Offer {
        public Tier best(int amount) {
            Tier best = null;
            for (Tier t : tiers) if (amount >= t.full() && (best == null || t.cut() > best.cut())) best = t;
            return best;
        }
    }

    record Tier(int full, int cut) {
    }

    /** 优惠券。cut 大于 0 是减多少钱，不然就按 rate 打折，maxCut 是最多减多少（0 不封顶） */
    record Coupon(String name, Scope scope, int threshold, int cut, int rate, int maxCut) implements Offer {
        public int cutOf(int amount) {
            if (amount < threshold || amount <= 0) return 0;
            int off = cut > 0 ? cut : amount - percent(amount, rate);
            if (cut == 0 && maxCut > 0) off = Math.min(off, maxCut);
            return Math.min(off, amount);
        }
    }
}
