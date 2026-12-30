package com.wanxuan.shop.admin;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.search.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 主数据检索与批量维护。SQL 全部走 ProductQueryMapper，分「注解方式」和「XML 动态 SQL」两条路，
 * 想对照 MyBatis-Plus 的接口方式可以看 ProductAdminController。
 */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class ProductQueryController {
    private final ProductQueryMapper queries;
    private final Categories categories;
    private final SearchService search;

    public record BatchStatusReq(List<Long> ids, String status) {
    }

    public record StatRow(long categoryId, String categoryName, long productCount, long sales, int minPrice) {
    }

    /** 多条件检索：关键词、品牌、类目、状态、价格区间、排序，填几个就查几个 */
    @GetMapping("/query")
    public R<PageResult<ProductHit>> query(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String brand,
                                           @RequestParam(required = false) Long categoryId,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) Integer minPrice,
                                           @RequestParam(required = false) Integer maxPrice,
                                           @RequestParam(required = false) String sortBy,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        ProductQuery q = new ProductQuery(text(keyword), text(brand),
                categoryId == null ? null : List.copyOf(categories.withChildren(categoryId)),
                text(status), minPrice, maxPrice, text(sortBy));
        int safeSize = Math.min(Math.max(size, 1), 100);
        long offset = (Math.max(page, 1) - 1L) * safeSize;
        long total = queries.count(q);
        List<ProductHit> items = total == 0 ? List.of() : queries.search(q, (int) offset, safeSize);
        return R.ok(new PageResult<>(total, items));
    }

    /** 勾几行改上下架状态，一条 UPDATE 搞定 */
    @PutMapping("/batch-status")
    public R<Integer> batchStatus(@RequestBody BatchStatusReq req) {
        if (req.ids() == null || req.ids().isEmpty()) throw new BizException("先勾上要改的商品");
        if (req.ids().size() > 200) throw new BizException("一次最多改 200 件");
        if (!"ON".equals(req.status()) && !"OFF".equals(req.status())) throw new BizException("状态只有 ON 和 OFF");
        int changed = queries.batchStatus(req.ids(), req.status());
        req.ids().forEach(search::onProductChanged);
        return R.ok(changed);
    }

    /** 类目维度的商品数、销量、最低价，注解 SQL 直接贴在本方法对应的 Mapper 上 */
    @GetMapping("/stats/category")
    public R<List<StatRow>> stats(@RequestParam(defaultValue = "ON") String status) {
        List<StatRow> rows = queries.statsByCategory(status).stream()
                .map(s -> new StatRow(s.getCategoryId(), categories.name(s.getCategoryId()),
                        s.getProductCount(), s.getSales(), s.getMinPrice()))
                .toList();
        return R.ok(rows);
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
