package com.wanxuan.shop.price;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 一条优惠规则怎么算。第二、三版共用，加一种新优惠就加一个实现，不用动别的 */
interface OfferRule {
    void apply(Working w);

    /** 先后顺序写死在这里：单品折扣 → 满减（范围小的先算）→ 优惠券。顺序不同，结果就不同 */
    static List<OfferRule> ordered(List<Offer> offers, Offer.Coupon coupon) {
        List<OfferRule> rules = new ArrayList<>();
        List<Offer.Discount> discounts = offers.stream().filter(o -> o instanceof Offer.Discount)
                .map(o -> (Offer.Discount) o).toList();
        if (!discounts.isEmpty()) rules.add(new BestDiscount(discounts));
        offers.stream().filter(o -> o instanceof Offer.FullCut).map(o -> (Offer.FullCut) o)
                .sorted(Comparator.comparing(f -> f.scope().width())).forEach(f -> rules.add(new FullCutRule(f)));
        if (coupon != null) rules.add(new CouponRule(coupon));
        return rules;
    }

    /** 一件商品赶上几个折扣时，只用最低的那个，不能折上折 */
    record BestDiscount(List<Offer.Discount> discounts) implements OfferRule {
        @Override
        public void apply(Working w) {
            var sums = new java.util.LinkedHashMap<String, Integer>();
            for (int i = 0; i < w.items().size(); i++) {
                int line = i;
                Offer.Discount best = discounts.stream().filter(d -> w.covers(d.scope(), line))
                        .min(Comparator.comparing(Offer.Discount::rate)).orElse(null);
                if (best == null) continue;
                PriceItem item = w.items().get(i);
                // 先算一件打完折多少钱，再乘件数，和商品页上显示的单价对得上
                int cut = (item.price() - discounted(item.price(), best.rate())) * item.quantity();
                w.cutLine(i, best.name(), cut);
                sums.merge(best.name(), cut, Integer::sum);
            }
            sums.forEach((name, amount) -> w.step(name, "单品折扣", amount));
        }
    }

    record FullCutRule(Offer.FullCut offer) implements OfferRule {
        @Override
        public void apply(Working w) {
            Offer.Tier tier = offer.best(w.sum(offer.scope()));
            if (tier == null) return;
            int cut = Math.min(tier.cut(), w.total() - PriceEngine.MIN_PAY);
            w.share(offer.scope(), offer.name(), cut);
            w.step(offer.name(), "满减活动", cut);
        }
    }

    record CouponRule(Offer.Coupon coupon) implements OfferRule {
        @Override
        public void apply(Working w) {
            int cut = Math.min(coupon.cutOf(w.sum(coupon.scope())), w.total() - PriceEngine.MIN_PAY);
            if (cut <= 0) return;
            w.share(coupon.scope(), coupon.name(), cut);
            w.step(coupon.name(), "优惠券", cut);
        }
    }

    static int discounted(int price, int rate) {
        return Math.max(1, Offer.percent(price, rate));
    }
}
