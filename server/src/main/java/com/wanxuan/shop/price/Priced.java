package com.wanxuan.shop.price;

import java.util.List;

/** 算价的结果 */
public record Priced(List<Line> lines, List<Step> steps, int origin, int pay) {
    /** 某一种优惠分到这一行多少 */
    public record Cut(String rule, int amount) {
    }

    /** 一行商品：原价多少、每种优惠分到多少、最后付多少 */
    public record Line(PriceItem item, List<Cut> cuts, int pay) {
    }

    /** 小票上的一笔优惠 */
    public record Step(String rule, String text, int amount) {
    }

    public int discount() {
        return origin - pay;
    }
}
