package com.wanxuan.shop.product;

import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.price.Promotions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 把商品编号变成列表里能显示的样子：打折后的价、活动标签 */
@Component
@RequiredArgsConstructor
public class ProductCards {
    private final ProductMapper products;
    private final Categories categories;
    private final Promotions promotions;

    public List<ProductCard> of(List<Long> ids) {
        return of(ids, Set.of());
    }

    /**
     * 顺序和传进来的编号一致。
     *
     * @param wanted 用户在找哪几种颜色大类。搜“红色连衣裙”，图上就该画它的红色款，不是第一种颜色
     */
    public List<ProductCard> of(List<Long> ids, Set<String> wanted) {
        if (ids.isEmpty()) return List.of();
        Map<Long, Product> byId = products.selectByIds(ids).stream().collect(Collectors.toMap(Product::getId, p -> p));
        return ids.stream().map(byId::get).filter(Objects::nonNull).map(p -> card(p, null, wanted)).toList();
    }

    /** sku 不为空时是“每种规格当一个商品”的老做法 */
    public ProductCard card(Product p, Sku sku) {
        return card(p, sku, Set.of());
    }

    private ProductCard card(Product p, Sku sku, Set<String> wanted) {
        int origin = sku == null ? p.getMinPrice() : sku.getPrice();
        int price = promotions.priceAfterDiscount(p.getId(), p.getCategoryId(), origin);
        List<String> colors = Csv.split(p.getColors());
        String first = colors.isEmpty() ? "" : colors.get(0);
        String color = sku != null ? sku.getColor()
                : colors.stream().filter(c -> wanted.contains(Colors.family(c))).findFirst().orElse(first);
        return new ProductCard(p.getId(), sku == null ? null : sku.getId(), p.getTitle(), p.getBrand(),
                categories.art(p.getCategoryId()), color, price, price == origin ? null : origin, p.getSales(), p.getScore(),
                promotions.tags(p.getId(), p.getCategoryId()), sku == null ? null : sku.getSpecText());
    }
}
