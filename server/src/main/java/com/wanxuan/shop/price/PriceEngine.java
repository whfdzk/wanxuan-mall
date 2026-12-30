package com.wanxuan.shop.price;

import java.util.List;

/**
 * 【亮点 优惠计算】给商品和能用的优惠，算出要付多少、每件摊到多少、退几件该退多少。
 * 三版各一个实现类，看 app.price.version。都是纯计算，不碰数据库，所以能拿一万种随机组合去试。
 */
public interface PriceEngine {
    /** 再怎么优惠也至少付 1 分，不然没法走付款 */
    int MIN_PAY = 1;

    int version();

    /**
     * @param offers 自动生效的活动（打折、满减）
     * @param coupon 用户选的券，没有就是 null
     */
    Priced calculate(List<PriceItem> items, List<Offer> offers, Offer.Coupon coupon);

    /**
     * 退 count 件该退多少。
     *
     * @param linePay     这一行一共付了多少
     * @param quantity    这一行一共几件
     * @param refundedQty 之前退过几件
     * @param refunded    之前退了多少钱
     */
    int refund(int linePay, int quantity, int refundedQty, int refunded, int count);
}
