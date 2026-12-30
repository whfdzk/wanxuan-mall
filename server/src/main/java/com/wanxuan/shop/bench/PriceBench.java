package com.wanxuan.shop.bench;

import com.wanxuan.shop.price.Offer;
import com.wanxuan.shop.price.PriceEngine;
import com.wanxuan.shop.price.PriceItem;
import com.wanxuan.shop.price.Priced;
import com.wanxuan.shop.price.Scope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** 随机造一万种购物车和优惠的组合，三版都算一遍，看哪里差钱。纯计算，不碰数据库 */
@Component
public class PriceBench {
    private final List<PriceEngine> engines;

    public PriceBench(List<PriceEngine> engines) {
        this.engines = engines.stream().sorted(Comparator.comparing(PriceEngine::version)).toList();
    }

    /**
     * @param wrongTotal  总价和第三版不一样的有几单
     * @param wrongLines  每行实付加起来不等于总价的有几单
     * @param wrongRefund 一件一件全退完，退的钱加起来不等于付的钱的有几单
     * @param unfair      没参加活动的商品，也被摊上了优惠的有几单
     * @param maxGap      差得最多的一单差几分
     */
    public record Row(int version, int wrongTotal, int wrongLines, int wrongRefund, int unfair, int maxGap) {
    }

    public record Report(int count, List<Row> rows) {
    }

    private record Case(List<PriceItem> items, List<Offer> offers, Offer.Coupon coupon) {
    }

    public Report run(int count) {
        List<Case> cases = new ArrayList<>();
        Random r = new Random(20260101);
        for (int i = 0; i < Math.min(count, 200_000); i++) cases.add(random(r));
        PriceEngine right = engines.get(engines.size() - 1);
        return new Report(cases.size(), engines.stream().map(e -> test(e, right, cases)).toList());
    }

    private Row test(PriceEngine engine, PriceEngine right, List<Case> cases) {
        int total = 0, lines = 0, refund = 0, unfair = 0, gap = 0;
        for (Case c : cases) {
            Priced p = engine.calculate(c.items(), c.offers(), c.coupon());
            int should = right.calculate(c.items(), c.offers(), c.coupon()).pay();
            if (p.pay() != should) total++;
            int sum = p.lines().stream().mapToInt(Priced.Line::pay).sum();
            if (sum != p.pay()) lines++;
            int back = p.lines().stream().mapToInt(l -> refundOneByOne(engine, l)).sum();
            if (back != p.pay()) refund++;
            gap = Math.max(gap, Math.max(Math.abs(sum - p.pay()), Math.max(Math.abs(back - p.pay()), Math.abs(p.pay() - should))));
            if (unfair(c, p)) unfair++;
        }
        return new Row(engine.version(), total, lines, refund, unfair, gap);
    }

    private int refundOneByOne(PriceEngine engine, Priced.Line line) {
        int back = 0;
        for (int i = 0; i < line.item().quantity(); i++) back += engine.refund(line.pay(), line.item().quantity(), i, back, 1);
        return back;
    }

    /** 哪种优惠都没参加的商品，应该一分不减 */
    private boolean unfair(Case c, Priced p) {
        for (Priced.Line l : p.lines()) {
            boolean joined = c.offers().stream().anyMatch(o -> o.scope().covers(l.item().productId(), l.item().categoryId()))
                    || c.coupon() != null && c.coupon().scope().covers(l.item().productId(), l.item().categoryId());
            if (!joined && l.pay() != l.item().origin()) return true;
        }
        return false;
    }

    private Case random(Random r) {
        List<PriceItem> items = new ArrayList<>();
        int n = 1 + r.nextInt(6);
        for (int i = 0; i < n; i++) items.add(new PriceItem(i + 1, i + 1, 1 + r.nextInt(4), 100 + r.nextInt(50000), 1 + r.nextInt(5)));
        List<Offer> offers = new ArrayList<>();
        if (r.nextBoolean()) offers.add(new Offer.Discount("打折", scope(r), 50 + r.nextInt(49)));
        if (r.nextInt(3) == 0) offers.add(new Offer.Discount("另一个打折", scope(r), 60 + r.nextInt(39)));
        if (r.nextInt(3) > 0) {
            int full = 1000 + r.nextInt(50000);
            offers.add(new Offer.FullCut("满减", scope(r), List.of(new Offer.Tier(full, 1 + r.nextInt(full / 3)), new Offer.Tier(full * 2, 1 + r.nextInt(full)))));
        }
        if (r.nextInt(3) == 0) {
            int full = 1000 + r.nextInt(20000);
            offers.add(new Offer.FullCut("类目满减", scope(r), List.of(new Offer.Tier(full, 1 + r.nextInt(full / 4)))));
        }
        return new Case(items, offers, r.nextInt(3) == 0 ? null : coupon(r));
    }

    private Offer.Coupon coupon(Random r) {
        int threshold = r.nextInt(4) == 0 ? 0 : 1000 + r.nextInt(40000);
        return r.nextBoolean()
                ? new Offer.Coupon("券", scope(r), threshold, 1 + r.nextInt(Math.max(500, threshold / 2)), 100, 0)
                : new Offer.Coupon("折扣券", scope(r), threshold, 0, 70 + r.nextInt(29), r.nextBoolean() ? 0 : 500 + r.nextInt(5000));
    }

    private Scope scope(Random r) {
        return switch (r.nextInt(3)) {
            case 0 -> Scope.ALL;
            case 1 -> new Scope(false, Set.of((long) 1 + r.nextInt(4)), Set.of());
            default -> new Scope(false, Set.of(), Set.of((long) 1 + r.nextInt(6)));
        };
    }
}
