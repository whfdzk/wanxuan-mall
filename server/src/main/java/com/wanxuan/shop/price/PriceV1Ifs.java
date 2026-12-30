package com.wanxuan.shop.price;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 第一版：一堆判断堆在一起，用小数算钱。
 * 毛病：0.1 + 0.2 这类小数本来就不准，乘来除去误差会冒出来；加一种新优惠就要改这个大方法；
 * 每一行付多少是按比例估的，加起来经常和总价差几分。
 */
@Component
public class PriceV1Ifs implements PriceEngine {
    @Override
    public int version() {
        return 1;
    }

    @Override
    public Priced calculate(List<PriceItem> items, List<Offer> offers, Offer.Coupon coupon) {
        double total = 0, origin = 0;
        List<Priced.Step> steps = new ArrayList<>();
        double[] line = new double[items.size()];
        for (int i = 0; i < items.size(); i++) {
            PriceItem item = items.get(i);
            line[i] = item.price() / 100.0 * item.quantity();
            origin += line[i];
            double best = 1;
            for (Offer o : offers) {
                if (o instanceof Offer.Discount d && d.scope().covers(item.productId(), item.categoryId())) {
                    best = Math.min(best, d.rate() / 100.0);
                }
            }
            line[i] = line[i] * best;
            total += line[i];
        }
        if (total < origin) steps.add(new Priced.Step("单品折扣", "单品折扣", cent(origin - total)));

        for (Offer o : offers) {
            if (o instanceof Offer.FullCut f) {
                double in = 0;
                for (int i = 0; i < items.size(); i++) {
                    if (f.scope().covers(items.get(i).productId(), items.get(i).categoryId())) in += line[i];
                }
                Offer.Tier tier = f.best((int) (in * 100));
                if (tier != null) {
                    total -= tier.cut() / 100.0;
                    steps.add(new Priced.Step(f.name(), "满减活动", tier.cut()));
                }
            }
        }
        if (coupon != null) {
            double in = 0;
            for (int i = 0; i < items.size(); i++) {
                if (coupon.scope().covers(items.get(i).productId(), items.get(i).categoryId())) in += line[i];
            }
            // 券的门槛看的是满减之前的钱，这里又忘了扣掉满减，是这种写法最常见的错
            int cut = coupon.cutOf((int) (in * 100));
            total -= cut / 100.0;
            if (cut > 0) steps.add(new Priced.Step(coupon.name(), "优惠券", cut));
        }
        total = Math.max(total, 0.01);

        List<Priced.Line> lines = new ArrayList<>();
        for (PriceItem item : items) {
            // 按原价占比估算每一行付了多少，每行各自四舍五入
            double share = item.origin() / 100.0 / origin * total;
            lines.add(new Priced.Line(item, List.of(), cent(share)));
        }
        return new Priced(lines, steps, cent(origin), cent(total));
    }

    @Override
    public int refund(int linePay, int quantity, int refundedQty, int refunded, int count) {
        return cent(linePay / 100.0 / quantity * count);
    }

    private static int cent(double yuan) {
        return (int) Math.round(yuan * 100);
    }
}
