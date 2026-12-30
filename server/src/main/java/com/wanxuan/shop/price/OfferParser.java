package com.wanxuan.shop.price;

import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.coupon.Coupon;
import com.wanxuan.shop.product.Categories;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 把数据库里的活动、券变成算价用的样子，顺便拼出给人看的说明 */
@Component
@RequiredArgsConstructor
public class OfferParser {
    private final JsonMapper json;
    private final Categories categories;

    public record Rate(int rate) {
    }

    public Offer of(Promotion p) {
        Scope scope = scope(p.getScopeType(), p.getScopeIds());
        if ("DISCOUNT".equals(p.getType())) {
            return new Offer.Discount(p.getName(), scope, json.readValue(p.getRule(), Rate.class).rate());
        }
        return new Offer.FullCut(p.getName(), scope, json.readValue(p.getRule(), new TypeReference<List<Offer.Tier>>() {
        }));
    }

    public Offer.Coupon of(Coupon c) {
        return new Offer.Coupon(c.getName(), scope(c.getScopeType(), c.getScopeIds()), c.getThreshold(),
                "CUT".equals(c.getType()) ? c.getCut() : 0, c.getRate(), c.getMaxCut());
    }

    private Scope scope(String type, String ids) {
        if ("ALL".equals(type)) return Scope.ALL;
        List<Long> list = Csv.ids(ids);
        if ("PRODUCT".equals(type)) return new Scope(false, Set.of(), Set.copyOf(list));
        Set<Long> all = new HashSet<>();
        list.forEach(id -> all.addAll(categories.withChildren(id)));
        return new Scope(false, all, Set.of());
    }

    /** “8.5折”“满300减40，满600减90” */
    public String text(Offer offer) {
        if (offer instanceof Offer.Discount d) return fold(d.rate());
        if (offer instanceof Offer.FullCut f) {
            return f.tiers().stream().map(t -> "满" + yuan(t.full()) + "减" + yuan(t.cut())).collect(Collectors.joining("，"));
        }
        Offer.Coupon c = (Offer.Coupon) offer;
        String what = c.cut() > 0 ? "减" + yuan(c.cut()) : "打" + fold(c.rate()) + (c.maxCut() > 0 ? "，最多减" + yuan(c.maxCut()) : "");
        return c.threshold() > 0 ? "满" + yuan(c.threshold()) + what : c.cut() > 0 ? "立减" + yuan(c.cut()) : what;
    }

    public String scopeText(String type, String ids) {
        return switch (type) {
            case "ALL" -> "全场通用";
            case "CATEGORY" -> Csv.ids(ids).stream().map(categories::name).collect(Collectors.joining("、")) + "可用";
            default -> "指定商品可用";
        };
    }

    private static String fold(int rate) {
        return rate % 10 == 0 ? rate / 10 + "折" : rate / 10 + "." + rate % 10 + "折";
    }

    public static String yuan(int cent) {
        return BigDecimal.valueOf(cent, 2).stripTrailingZeros().toPlainString();
    }
}
