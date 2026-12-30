package com.wanxuan.shop;

import com.wanxuan.shop.bench.PriceBench;
import com.wanxuan.shop.price.Offer;
import com.wanxuan.shop.price.PriceItem;
import com.wanxuan.shop.price.PriceV1Ifs;
import com.wanxuan.shop.price.PriceV2Rules;
import com.wanxuan.shop.price.PriceV3Share;
import com.wanxuan.shop.price.Priced;
import com.wanxuan.shop.price.Scope;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** 优惠计算，纯算数，不需要数据库 */
class PriceTest {
    private final PriceV3Share v3 = new PriceV3Share();
    private static final Scope CLOTHES = new Scope(false, Set.of(1L), Set.of());

    private static PriceItem item(long id, long category, int price, int quantity) {
        return new PriceItem(id, id, category, price, quantity);
    }

    @Test
    void 折扣_满减_券_按顺序一层一层减() {
        // 衣服 199 元 × 2，85 折后 338.3；满 300 减 40 剩 298.3；券满 200 减 20 剩 278.3
        Priced p = v3.calculate(List.of(item(1, 1, 19900, 2)),
                List.of(new Offer.Discount("8.5折", CLOTHES, 85), new Offer.FullCut("满减", Scope.ALL, List.of(new Offer.Tier(30000, 4000)))),
                new Offer.Coupon("券", Scope.ALL, 20000, 2000, 100, 0));
        assertThat(p.origin()).isEqualTo(39800);
        assertThat(p.pay()).isEqualTo(27830);
        assertThat(p.steps()).extracting(Priced.Step::amount).containsExactly(5970, 4000, 2000);
    }

    @Test
    void 三件一样的分十块钱_一分不丢() {
        Priced p = v3.calculate(List.of(item(1, 1, 1000, 1), item(2, 1, 1000, 1), item(3, 1, 1000, 1)),
                List.of(new Offer.FullCut("满减", Scope.ALL, List.of(new Offer.Tier(3000, 1000)))), null);
        assertThat(p.lines()).extracting(l -> l.cuts().get(0).amount()).containsExactlyInAnyOrder(334, 333, 333);
        assertThat(p.lines().stream().mapToInt(Priced.Line::pay).sum()).isEqualTo(p.pay()).isEqualTo(2000);
    }

    @Test
    void 没参加活动的商品_一分不减() {
        Priced p = v3.calculate(List.of(item(1, 1, 30000, 1), item(2, 9, 500, 1)),
                List.of(new Offer.FullCut("衣服满减", CLOTHES, List.of(new Offer.Tier(30000, 4000)))), null);
        assertThat(p.lines().get(1).pay()).isEqualTo(500);
        assertThat(p.lines().get(0).pay()).isEqualTo(26000);
        // 第二版会把别人的优惠也摊给它，退它的时候就少退了
        Priced old = new PriceV2Rules().calculate(List.of(item(1, 1, 30000, 1), item(2, 9, 500, 1)),
                List.of(new Offer.FullCut("衣服满减", CLOTHES, List.of(new Offer.Tier(30000, 4000)))), null);
        assertThat(old.lines().get(1).pay()).isLessThan(500);
    }

    @Test
    void 满减够几档用最高的那档() {
        Offer.FullCut f = new Offer.FullCut("满减", Scope.ALL, List.of(new Offer.Tier(30000, 4000), new Offer.Tier(60000, 9000)));
        assertThat(f.best(29999)).isNull();
        assertThat(f.best(30000).cut()).isEqualTo(4000);
        assertThat(f.best(80000).cut()).isEqualTo(9000);
    }

    @Test
    void 券比商品还贵_也至少付一分() {
        Priced p = v3.calculate(List.of(item(1, 1, 300, 1)), List.of(), new Offer.Coupon("立减5元", Scope.ALL, 0, 500, 100, 0));
        assertThat(p.pay()).isEqualTo(1);
    }

    @Test
    void 三件付一百分_一件一件退_最后补齐零头() {
        int a = v3.refund(100, 3, 0, 0, 1), b = v3.refund(100, 3, 1, a, 1), c = v3.refund(100, 3, 2, a + b, 1);
        assertThat(List.of(a, b, c)).containsExactly(33, 33, 34);
        assertThat(v3.refund(100, 3, 1, a, 2)).isEqualTo(67);
    }

    @Test
    void 随机两万种组合_第三版一分不差() {
        PriceBench.Report r = new PriceBench(List.of(new PriceV1Ifs(), new PriceV2Rules(), v3)).run(20_000);
        PriceBench.Row row = r.rows().get(2);
        assertThat(row.version()).isEqualTo(3);
        assertThat(row.wrongLines() + row.wrongRefund() + row.unfair()).isZero();
        assertThat(r.rows().get(1).wrongTotal()).isZero();
        assertThat(r.rows().get(1).wrongRefund()).isPositive();
        assertThat(r.rows().get(0).wrongTotal()).isPositive();
    }

    @Test
    void 金额很大时打折券也不会算错() {
        // 25 万元打九折减 2.5 万元。用 int 乘会溢出成负数，算出来几乎不要钱
        Offer.Coupon c = new Offer.Coupon("九折券", Scope.ALL, 0, 0, 90, 0);
        assertThat(c.cutOf(25_000_000)).isEqualTo(2_500_000);
        assertThat(c.cutOf(333)).isEqualTo(33);
    }
}
