package com.wanxuan.shop.search;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Category;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.search.index.Meta;
import com.wanxuan.shop.search.index.SearchDoc;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 建索引要的商品从数据库里怎么读 */
@Component
@RequiredArgsConstructor
class ProductDocs {
    private static final int BATCH = 2000;
    private static final LocalDateTime LONG_AGO = LocalDateTime.of(2000, 1, 1, 0, 0);

    private final ProductMapper products;
    private final Categories categories;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    /** 商品表现在的样子 */
    Meta.Stamp stamp() {
        return jdbc.queryForObject("SELECT COUNT(*), MAX(updated_at), COALESCE(MAX(id), 0) FROM product", (rs, i) -> {
            LocalDateTime last = rs.getObject(2, LocalDateTime.class);
            return new Meta.Stamp(rs.getLong(1), last == null ? LONG_AGO : last, rs.getLong(3));
        });
    }

    List<String> brands() {
        return jdbc.queryForList("SELECT DISTINCT brand FROM product", String.class);
    }

    /** 上架的商品一批批读，不一次全拉进内存。按编号往后翻，不用 OFFSET，翻到后面也一样快 */
    void eachOnSale(Consumer<SearchDoc> consumer) {
        for (long after = 0; ; ) {
            List<Product> batch = products.selectList(columns().eq(Product::getStatus, "ON").gt(Product::getId, after)
                    .orderByAsc(Product::getId).last("LIMIT " + BATCH));
            batch.forEach(p -> consumer.accept(toDoc(p)));
            if (batch.size() < BATCH) return;
            after = batch.get(batch.size() - 1).getId();
        }
    }

    long countSince(LocalDateTime time) {
        return products.selectCount(Wrappers.<Product>lambdaQuery().ge(Product::getUpdatedAt, time));
    }

    long countAfterId(long id) {
        return products.selectCount(Wrappers.<Product>lambdaQuery().gt(Product::getId, id));
    }

    /** 包括下架的，调用的人自己分 */
    List<Product> changedSince(LocalDateTime time) {
        return products.selectList(columns().ge(Product::getUpdatedAt, time));
    }

    Product one(long id) {
        return products.selectById(id);
    }

    static boolean onSale(Product p) {
        return p != null && "ON".equals(p.getStatus());
    }

    private static LambdaQueryWrapper<Product> columns() {
        return Wrappers.<Product>lambdaQuery().select(Product::getId, Product::getCategoryId, Product::getBrand, Product::getTitle,
                Product::getColors, Product::getAttrs, Product::getMinPrice, Product::getSales, Product::getStatus);
    }

    SearchDoc toDoc(Product p) {
        Category category = categories.get(p.getCategoryId());
        String top = category == null ? "" : categories.name(category.getParentId());
        return new SearchDoc(p.getId(), p.getCategoryId().intValue(), category == null ? "" : category.getName(), top, p.getBrand(),
                p.getTitle(), Csv.split(p.getColors()), attrs(p.getAttrs()), p.getMinPrice(), p.getSales());
    }

    private Map<String, String> attrs(String text) {
        if (text == null || text.isBlank()) return Map.of();
        return json.readValue(text, new TypeReference<Map<String, String>>() {
        });
    }
}
