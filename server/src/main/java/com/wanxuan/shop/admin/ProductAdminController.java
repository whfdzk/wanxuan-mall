package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class ProductAdminController {
    private final ProductMapper products;
    private final SkuMapper skus;
    private final Categories categories;
    private final ProductAdminService service;
    private final JsonMapper json;

    public record Row(long id, String title, String brand, String categoryName, String art, String color, int minPrice, int skuCount, int stock,
                      int sales, String status, LocalDateTime updatedAt) {
    }

    public record SkuRow(long id, List<String> values, int price, int stock, int sold, String status) {
    }

    public record Detail(long id, long categoryId, String brand, String title, String subtitle, List<ProductAdminService.NameValue> attrs,
                         List<String> specNames, List<SkuRow> skus, String status) {
    }

    public record StatusReq(String status) {
    }

    @GetMapping
    public R<PageResult<Row>> page(@RequestParam(required = false) String keyword, @RequestParam(required = false) Long categoryId,
                                   @RequestParam(required = false) String status, @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        var query = Wrappers.<Product>lambdaQuery().eq(has(status), Product::getStatus, status)
                .and(has(keyword), q -> q.like(Product::getTitle, keyword).or().eq(has(keyword) && keyword.matches("[0-9]{1,9}"), Product::getId, keyword));
        if (categoryId != null) query.in(Product::getCategoryId, categories.withChildren(categoryId));
        long total = products.selectCount(query);
        List<Product> rows = products.selectList(query.orderByDesc(Product::getId).last(PageResult.limit(page, size)));
        if (rows.isEmpty()) return R.ok(new PageResult<>(total, List.of()));
        Map<Long, List<Sku>> bySku = skus.selectList(Wrappers.<Sku>lambdaQuery().eq(Sku::getStatus, "ON")
                .in(Sku::getProductId, rows.stream().map(Product::getId).toList())).stream().collect(Collectors.groupingBy(Sku::getProductId));
        return R.ok(new PageResult<>(total, rows.stream().map(p -> {
            List<Sku> list = bySku.getOrDefault(p.getId(), List.of());
            List<String> colors = Csv.split(p.getColors());
            return new Row(p.getId(), p.getTitle(), p.getBrand(), categories.name(p.getCategoryId()), categories.art(p.getCategoryId()),
                    colors.isEmpty() ? "" : colors.get(0), p.getMinPrice(), list.size(), list.stream().mapToInt(Sku::getStock).sum(),
                    p.getSales(), p.getStatus(), p.getUpdatedAt());
        }).toList()));
    }

    @GetMapping("/{id}")
    public R<Detail> detail(@PathVariable long id) {
        Product p = products.selectById(id);
        if (p == null) throw new BizException("没有这件商品");
        Map<String, String> attrs = json.readValue(p.getAttrs(), new TypeReference<>() {
        });
        List<String> names = Csv.split(p.getSpecNames());
        List<SkuRow> rows = skus.selectList(Wrappers.<Sku>lambdaQuery().eq(Sku::getProductId, id).orderByAsc(Sku::getId)).stream()
                .map(s -> new SkuRow(s.getId(), names.isEmpty() ? List.of() : List.of(s.getSpecText().split("/")), s.getPrice(), s.getStock(), s.getSold(), s.getStatus())).toList();
        return R.ok(new Detail(id, p.getCategoryId(), p.getBrand(), p.getTitle(), p.getSubtitle(),
                attrs.entrySet().stream().map(e -> new ProductAdminService.NameValue(e.getKey(), e.getValue())).toList(), names, rows, p.getStatus()));
    }

    @PostMapping
    public R<Long> add(@RequestBody ProductAdminService.ProductReq req) {
        return R.ok(service.save(null, req));
    }

    @PutMapping("/{id}")
    public R<Long> update(@PathVariable long id, @RequestBody ProductAdminService.ProductReq req) {
        return R.ok(service.save(id, req));
    }

    @PutMapping("/{id}/status")
    public R<Void> status(@PathVariable long id, @RequestBody StatusReq req) {
        service.status(id, req.status());
        return R.ok();
    }

    static boolean has(String s) {
        return s != null && !s.isBlank();
    }
}
