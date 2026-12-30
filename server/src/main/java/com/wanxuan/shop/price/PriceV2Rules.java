package com.wanxuan.shop.price;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 第二版：钱全用整数的“分”，每种优惠是一个小规则，按顺序一个一个过。总价不会再错。
 * 剩下的问题在分摊：只知道一共减了多少，不知道每一笔减在谁头上，最后按原价比例切一刀。
 * 切不尽的零头丢掉了，加起来会少几分；没参加活动的商品，也被摊上了别人的优惠。
 */
@Component
public class PriceV2Rules implements PriceEngine {
    @Override
    public int version() {
        return 2;
    }

    @Override
    public Priced calculate(List<PriceItem> items, List<Offer> offers, Offer.Coupon coupon) {
        Working w = new Working(items);
        for (OfferRule rule : OfferRule.ordered(offers, coupon)) rule.apply(w);
        int origin = w.origin(), pay = w.total();
        List<Priced.Line> lines = new ArrayList<>();
        for (PriceItem item : items) {
            lines.add(new Priced.Line(item, List.of(), (int) ((long) pay * item.origin() / origin)));
        }
        return new Priced(lines, w.steps(), origin, pay);
    }

    @Override
    public int refund(int linePay, int quantity, int refundedQty, int refunded, int count) {
        return linePay / quantity * count;
    }
}
