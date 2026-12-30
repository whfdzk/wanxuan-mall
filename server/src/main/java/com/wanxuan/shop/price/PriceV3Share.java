package com.wanxuan.shop.price;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 第三版：规则和第二版一样，但每一笔优惠当场就分到参加它的那几件商品上，一分不多一分不少。
 * 这样每一行付了多少是加减出来的，不是估的；退哪件就退它自己付的那份。
 */
@Component
public class PriceV3Share implements PriceEngine {
    @Override
    public int version() {
        return 3;
    }

    @Override
    public Priced calculate(List<PriceItem> items, List<Offer> offers, Offer.Coupon coupon) {
        Working w = new Working(items);
        for (OfferRule rule : OfferRule.ordered(offers, coupon)) rule.apply(w);
        return new Priced(w.lines(), w.steps(), w.origin(), w.total());
    }

    /**
     * 不按“每件多少钱 × 几件”算，除不尽会丢零头。
     * 算“退到现在一共该退多少”，减掉已经退过的，差多少退多少。最后一件退的时候，零头自然补齐。
     * 例：3 件一共付 100 分，一件一件退，依次是 33、33、34，加起来正好 100。
     */
    @Override
    public int refund(int linePay, int quantity, int refundedQty, int refunded, int count) {
        return (int) ((long) linePay * (refundedQty + count) / quantity) - refunded;
    }
}
