package com.wanxuan.shop.product;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.coupon.CouponService;
import com.wanxuan.shop.coupon.CouponView;
import com.wanxuan.shop.price.Promotions;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/products/{id}")
@RequiredArgsConstructor
public class ProductController {
    private final ProductMapper products;
    private final SkuMapper skus;
    private final ReviewMapper reviews;
    private final Categories categories;
    private final Promotions promotions;
    private final CouponService coupons;
    private final AppProps props;
    private final JsonMapper json;

    public record NameValue(String name, String value) {
    }

    public record Spec(String name, List<String> values) {
    }

    public record SkuView(long id, String specText, List<String> values, String color, int price, int finalPrice, int stock) {
    }

    public record Activity(long id, String name, String text) {
    }

    public record Detail(long id, String title, String subtitle, String brand, long categoryId, String categoryName, String art, int sales,
                         BigDecimal score, int reviewCount, List<NameValue> attrs, List<Spec> specs, List<SkuView> skus,
                         List<Activity> promotions, List<CouponView> coupons) {
    }

    public record ReviewView(long id, String nickname, int score, String content, String specText, LocalDateTime createdAt) {
    }

    public record ReviewPage(long total, List<ReviewView> items, long good, long bad, BigDecimal avg) {
    }

    @GetMapping
    public R<Detail> detail(@PathVariable long id, @RequestParam(required = false) Long skuId) {
        Product p = products.selectById(id);
        if (p == null || !"ON".equals(p.getStatus())) throw new BizException("这件商品下架了");
        List<Sku> rows = skus.selectList(Wrappers.<Sku>lambdaQuery().eq(Sku::getProductId, id).eq(Sku::getStatus, "ON").orderByAsc(Sku::getId));
        // 规格模块第一版：每种规格单独当一个商品，进来就只有这一种，想换颜色得回去重新找
        boolean flat = props.getSpec().getVersion() == 1 && skuId != null;
        if (flat) rows = rows.stream().filter(s -> s.getId().equals(skuId)).toList();
        List<SkuView> skuViews = rows.stream().map(s -> new SkuView(s.getId(), s.getSpecText(), List.of(s.getSpecText().split("/")), s.getColor(),
                s.getPrice(), promotions.priceAfterDiscount(id, p.getCategoryId(), s.getPrice()), s.getStock())).toList();
        Map<String, String> attrs = json.readValue(p.getAttrs(), new TypeReference<>() {
        });
        return R.ok(new Detail(id, p.getTitle(), p.getSubtitle(), p.getBrand(), p.getCategoryId(), categories.name(p.getCategoryId()),
                categories.art(p.getCategoryId()), p.getSales(), p.getScore(), p.getReviewCount(),
                attrs.entrySet().stream().map(e -> new NameValue(e.getKey(), e.getValue())).toList(),
                flat ? List.of() : specs(p, skuViews), skuViews,
                promotions.of(id, p.getCategoryId()).stream().map(a -> new Activity(a.id(), a.name(), a.text())).toList(),
                coupons.forProduct(Login.userIdOrNull(), id, p.getCategoryId())));
    }

    /** 从现有规格里把“颜色有哪几种、尺码有哪几种”归出来，顺序按第一次出现 */
    private List<Spec> specs(Product p, List<SkuView> skus) {
        List<String> names = Csv.split(p.getSpecNames());
        List<Spec> list = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            Set<String> values = new LinkedHashSet<>();
            for (SkuView s : skus) if (i < s.values().size()) values.add(s.values().get(i));
            list.add(new Spec(names.get(i), List.copyOf(values)));
        }
        return list;
    }

    @GetMapping("/reviews")
    public R<ReviewPage> reviews(@PathVariable long id, @RequestParam(defaultValue = "all") String level,
                                 @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        long good = reviews.selectCount(Wrappers.<Review>lambdaQuery().eq(Review::getProductId, id).ge(Review::getScore, 4));
        long bad = reviews.selectCount(Wrappers.<Review>lambdaQuery().eq(Review::getProductId, id).le(Review::getScore, 2));
        var query = Wrappers.<Review>lambdaQuery().eq(Review::getProductId, id)
                .ge("good".equals(level), Review::getScore, 4).le("bad".equals(level), Review::getScore, 2);
        long total = reviews.selectCount(query);
        List<ReviewView> items = reviews.selectList(query.orderByDesc(Review::getCreatedAt).last(PageResult.limit(page, size))).stream()
                .map(r -> new ReviewView(r.getId(), r.getNickname(), r.getScore(), r.getContent(), r.getSpecText(), r.getCreatedAt())).toList();
        Product p = products.selectById(id);
        return R.ok(new ReviewPage(total, items, good, bad, p == null ? BigDecimal.ZERO : p.getScore()));
    }
}
