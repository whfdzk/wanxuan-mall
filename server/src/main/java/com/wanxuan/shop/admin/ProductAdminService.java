package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.Tx;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import com.wanxuan.shop.search.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 保存商品和规格。已有的规格按“酒红/M”这样的文字对应，删掉的只下架不删行，老订单还指着它 */
@Service
@RequiredArgsConstructor
public class ProductAdminService {
    private static final int MAX_SKUS = 200;
    private final ProductMapper products;
    private final SkuMapper skus;
    private final Categories categories;
    private final SearchService search;
    private final JsonMapper json;

    public record NameValue(String name, String value) {
    }

    public record SkuReq(List<String> values, int price, int stock) {
        String text() {
            return values == null || values.isEmpty() ? "默认" : String.join("/", values);
        }
    }

    public record ProductReq(long categoryId, String brand, String title, String subtitle, List<NameValue> attrs, List<String> specNames,
                             List<SkuReq> skus) {
    }

    @Transactional
    public long save(Long id, ProductReq req) {
        check(req);
        Product p = id == null ? new Product() : products.selectById(id);
        if (p == null) throw new BizException("没有这件商品");
        int colorAt = req.specNames() == null ? -1 : req.specNames().indexOf("颜色");
        p.setCategoryId(req.categoryId());
        p.setBrand(req.brand().trim());
        p.setTitle(req.title().trim());
        p.setSubtitle(req.subtitle() == null ? "" : req.subtitle().trim());
        p.setAttrs(attrs(req.attrs()));
        p.setSpecNames(Csv.join(req.specNames()));
        p.setColors(colorAt < 0 ? "" : req.skus().stream().map(s -> s.values().get(colorAt)).distinct().collect(Collectors.joining(",")));
        p.setMinPrice(req.skus().stream().mapToInt(SkuReq::price).min().orElseThrow());
        if (id == null) {
            p.setSales(0);
            p.setScore(BigDecimal.valueOf(5));
            p.setReviewCount(0);
            p.setStatus("ON");
        }
        // 时间交给数据库自己更新，搜索索引靠它判断有没有变过
        p.setUpdatedAt(null);
        products.insertOrUpdate(p);
        saveSkus(p.getId(), req, colorAt);
        long productId = p.getId();
        Tx.afterCommit(() -> search.onProductChanged(productId));
        return productId;
    }

    private void saveSkus(long productId, ProductReq req, int colorAt) {
        Map<String, Sku> old = skus.selectList(Wrappers.<Sku>lambdaQuery().eq(Sku::getProductId, productId)).stream()
                .collect(Collectors.toMap(Sku::getSpecText, s -> s));
        for (SkuReq r : req.skus()) {
            Sku exist = old.remove(r.text());
            if (exist != null) {
                // 只改价格和上架状态。库存这会儿可能正有人在买，拿页面上的旧数字盖过去就错了，要改走库存调整
                skus.update(Wrappers.<Sku>lambdaUpdate().eq(Sku::getId, exist.getId()).set(Sku::getPrice, r.price()).set(Sku::getStatus, "ON"));
                continue;
            }
            Sku s = new Sku();
            s.setProductId(productId);
            s.setSpecText(r.text());
            s.setColor(colorAt < 0 ? "" : r.values().get(colorAt));
            s.setPrice(r.price());
            s.setStock(r.stock());
            s.setSold(0);
            s.setStatus("ON");
            skus.insert(s);
        }
        if (!old.isEmpty()) {
            skus.update(Wrappers.<Sku>lambdaUpdate().in(Sku::getId, old.values().stream().map(Sku::getId).toList()).set(Sku::getStatus, "OFF"));
        }
    }

    private String attrs(List<NameValue> list) {
        Map<String, String> map = new LinkedHashMap<>();
        if (list != null) list.stream().filter(a -> a.name() != null && !a.name().isBlank()).forEach(a -> map.put(a.name().trim(), a.value() == null ? "" : a.value().trim()));
        String text = json.writeValueAsString(map);
        need(text.length() <= 300, "属性太长了，删几条");
        return text;
    }

    private void check(ProductReq req) {
        var category = categories.get(req.categoryId());
        need(category != null && category.getParentId() != 0, "请选到二级类目");
        need(req.title() != null && !req.title().isBlank() && req.title().length() <= 80, "标题 1 到 80 个字");
        need(req.brand() != null && !req.brand().isBlank() && req.brand().length() <= 20, "品牌 1 到 20 个字");
        need(req.skus() != null && !req.skus().isEmpty(), "至少要有一种规格");
        need(req.skus().size() <= MAX_SKUS, "规格组合太多了，最多 " + MAX_SKUS + " 种");
        int names = req.specNames() == null ? 0 : req.specNames().size();
        need(names <= 3, "最多三种规格");
        Set<String> seen = new HashSet<>();
        for (SkuReq s : req.skus()) {
            need((s.values() == null ? 0 : s.values().size()) == names, "规格的值没有填全");
            need(names == 0 || s.values().stream().allMatch(v -> v != null && !v.isBlank() && !v.contains("/") && !v.contains(",")), "规格的值不能是空的，也不能带 / 和逗号");
            need(s.text().length() <= 60 && seen.add(s.text()), "规格“" + s.text() + "”重复了或者太长");
            need(s.price() >= 1, "“" + s.text() + "”的价格要大于 0");
            need(s.stock() >= 0, "“" + s.text() + "”的库存不能是负数");
        }
        need(names > 0 || req.skus().size() == 1, "没有规格的商品只能有一行");
    }

    public void status(long id, String status) {
        need("ON".equals(status) || "OFF".equals(status), "状态不对");
        products.update(Wrappers.<Product>lambdaUpdate().eq(Product::getId, id).set(Product::getStatus, status));
        search.onProductChanged(id);
    }

    static void need(boolean ok, String message) {
        if (!ok) throw new BizException(message);
    }
}
