package com.wanxuan.shop.price;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Times;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 现在正在生效的活动。每个商品卡片都要用，放内存里，5 秒内最多查一次数据库 */
@Component
@RequiredArgsConstructor
public class Promotions {
    private static final long KEEP_MS = 5000;
    private final PromotionMapper mapper;
    private final OfferParser parser;
    private volatile Active cache = new Active(0, List.of());

    public record Item(long id, String name, String text, Offer offer) {
    }

    private record Active(long at, List<Item> items) {
    }

    public List<Item> active() {
        Active now = cache;
        if (System.currentTimeMillis() - now.at() < KEEP_MS) return now.items();
        List<Item> items = mapper.selectList(Wrappers.<Promotion>lambdaQuery().eq(Promotion::getStatus, "ON")
                        .le(Promotion::getStartAt, Times.now()).gt(Promotion::getEndAt, Times.now()).orderByAsc(Promotion::getId))
                .stream().map(p -> {
                    Offer offer = parser.of(p);
                    return new Item(p.getId(), p.getName(), parser.text(offer), offer);
                }).toList();
        cache = new Active(System.currentTimeMillis(), items);
        return items;
    }

    /** 管理端改了活动以后调，马上生效 */
    public void forget() {
        cache = new Active(0, List.of());
    }

    public List<Offer> offers() {
        return active().stream().map(Item::offer).toList();
    }

    public List<Item> of(long productId, long categoryId) {
        return active().stream().filter(i -> i.offer().scope().covers(productId, categoryId)).toList();
    }

    /** 商品页上显示的价：赶上几个折扣时按最低的算 */
    public int priceAfterDiscount(long productId, long categoryId, int price) {
        return of(productId, categoryId).stream().filter(i -> i.offer() instanceof Offer.Discount)
                .map(i -> ((Offer.Discount) i.offer()).rate()).min(Comparator.naturalOrder())
                .map(rate -> OfferRule.discounted(price, rate)).orElse(price);
    }

    /** 卡片上的小标签。满减有几档时只写第一档，写不下 */
    public List<String> tags(long productId, long categoryId) {
        List<String> tags = new ArrayList<>();
        for (Item i : of(productId, categoryId)) tags.add(i.text().split("，")[0]);
        return tags.stream().limit(3).toList();
    }
}
