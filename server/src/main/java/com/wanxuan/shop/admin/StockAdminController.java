package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.PageResult;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.StockLog;
import com.wanxuan.shop.product.StockLogMapper;
import com.wanxuan.shop.product.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/admin/stocks")
@RequiredArgsConstructor
public class StockAdminController {
    private static final int LOW = 10;
    private final JdbcTemplate jdbc;
    private final StockService stock;
    private final StockLogMapper logs;

    public record Row(long skuId, long productId, String title, String specText, String art, String color, int price, int stock, int sold) {
    }

    public record AdjustReq(long skuId, int delta, String note) {
    }

    @GetMapping
    public R<PageResult<Row>> page(@RequestParam(required = false) String keyword, @RequestParam(defaultValue = "false") boolean low,
                                   @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        StringBuilder where = new StringBuilder(" FROM sku s JOIN product p ON p.id = s.product_id JOIN category c ON c.id = p.category_id WHERE s.status = 'ON'");
        List<Object> args = new ArrayList<>();
        if (low) where.append(" AND s.stock < ").append(LOW);
        if (ProductAdminController.has(keyword)) {
            where.append(" AND p.title LIKE ?");
            args.add("%" + keyword.trim() + "%");
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + where, Long.class, args.toArray());
        String order = low ? " ORDER BY s.stock, s.id " : " ORDER BY s.id ";
        List<Row> rows = jdbc.query("SELECT s.id, p.id, p.title, s.spec_text, c.art, s.color, s.price, s.stock, s.sold" + where + order + PageResult.limit(page, size),
                (rs, i) -> new Row(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getInt(7), rs.getInt(8), rs.getInt(9)),
                args.toArray());
        return R.ok(new PageResult<>(total == null ? 0 : total, rows));
    }

    @PostMapping("/adjust")
    @Transactional
    public R<Void> adjust(@RequestBody AdjustReq req) {
        String note = req.note() == null ? "" : req.note().trim();
        ProductAdminService.need(note.length() <= 40, "说明最多 40 个字");
        stock.adjust(req.skuId(), req.delta(), note);
        return R.ok();
    }

    @GetMapping("/{skuId}/logs")
    public R<PageResult<StockLog>> logs(@PathVariable long skuId, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        var query = Wrappers.<StockLog>lambdaQuery().eq(StockLog::getSkuId, skuId);
        long total = logs.selectCount(query);
        return R.ok(new PageResult<>(total, logs.selectList(query.orderByDesc(StockLog::getId).last(PageResult.limit(page, size)))));
    }
}
