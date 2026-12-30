package com.wanxuan.shop.search;

import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductCard;
import com.wanxuan.shop.product.ProductCards;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 规格模块第一版（每种颜色、每个码都单独当一个商品）时，列表就是这样查出来的：一种规格占一格。
 * 毛病一眼就能看到：搜“连衣裙”，前几页全是同一件衣服的不同尺码。
 */
@Component
@RequiredArgsConstructor
class FlatSearch {
    private static final String FROM = " FROM sku s JOIN product p ON p.id = s.product_id WHERE ";

    private final JdbcTemplate jdbc;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final ProductCards cards;

    record Page(long total, double costMs, List<ProductCard> items) {
    }

    Page search(SearchQuery q, Set<Long> categories) {
        long start = System.nanoTime();
        ProductWhere where = ProductWhere.skus(q, categories);
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + FROM + where.sql(), Long.class, where.args());
        List<Long> ids = jdbc.queryForList("SELECT s.id" + FROM + where.sql()
                + ProductWhere.orderBy(q.sort(), "s.price", "s.id") + ProductWhere.limit(q), Long.class, where.args());
        return new Page(total == null ? 0 : total, SearchResult.costMs(start), toCards(ids));
    }

    private List<ProductCard> toCards(List<Long> skuIds) {
        if (skuIds.isEmpty()) return List.of();
        Map<Long, Sku> skuById = skus.selectByIds(skuIds).stream().collect(Collectors.toMap(Sku::getId, s -> s));
        Set<Long> productIds = skuById.values().stream().map(Sku::getProductId).collect(Collectors.toSet());
        Map<Long, Product> productById = products.selectByIds(productIds).stream().collect(Collectors.toMap(Product::getId, p -> p));
        return skuIds.stream().map(skuById::get).filter(Objects::nonNull)
                .filter(s -> productById.containsKey(s.getProductId()))
                .map(s -> cards.card(productById.get(s.getProductId()), s)).toList();
    }
}
