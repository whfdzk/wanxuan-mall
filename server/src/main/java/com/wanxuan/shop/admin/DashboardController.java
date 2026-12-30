package com.wanxuan.shop.admin;

import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 首页看板的统计。都是按天、按小时汇总，直接写 SQL 最清楚。只算付过款的，按下单时间归到哪天哪个小时，不管后来退没退 */
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final JdbcTemplate jdbc;

    public record Cards(long todayOrders, long todayAmount, long unpaid, long toShip, long refundToday, long lowStock) {
    }

    public record HourRow(int hour, long orders, long amount) {
    }

    public record DayRow(LocalDate date, long orders, long amount) {
    }

    public record CategoryRow(String name, long amount) {
    }

    public record TopRow(long productId, String title, String art, String color, long sold, long amount) {
    }

    public record Dashboard(Cards cards, List<HourRow> hours, List<DayRow> days, List<CategoryRow> categories, List<TopRow> top) {
    }

    @GetMapping
    public R<Dashboard> dashboard() {
        LocalDate today = LocalDate.now();
        return R.ok(new Dashboard(cards(today), hours(today), days(today), categories(today), top(today)));
    }

    private Cards cards(LocalDate today) {
        return jdbc.queryForObject("""
                SELECT COUNT(*), COALESCE(SUM(pay_amount), 0),
                       (SELECT COUNT(*) FROM orders WHERE status = 'UNPAID'),
                       (SELECT COUNT(*) FROM orders WHERE status = 'PAID'),
                       (SELECT COALESCE(SUM(amount), 0) FROM refund WHERE created_at >= ?),
                       (SELECT COUNT(*) FROM sku WHERE status = 'ON' AND stock < 10)
                FROM orders WHERE paid_at IS NOT NULL AND created_at >= ?
                """, (rs, i) -> new Cards(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5), rs.getLong(6)), today, today);
    }

    /** 数据库只返回有数据的小时，没数据的要自己补 0，不然图会断 */
    private List<HourRow> hours(LocalDate today) {
        Map<Integer, HourRow> map = new HashMap<>();
        jdbc.query("""
                SELECT HOUR(created_at), COUNT(*), SUM(pay_amount) FROM orders
                WHERE created_at >= ? AND paid_at IS NOT NULL GROUP BY HOUR(created_at)
                """, rs -> { map.put(rs.getInt(1), new HourRow(rs.getInt(1), rs.getLong(2), rs.getLong(3))); }, today);
        List<HourRow> list = new ArrayList<>();
        for (int h = 0; h < 24; h++) list.add(map.getOrDefault(h, new HourRow(h, 0, 0)));
        return list;
    }

    private List<DayRow> days(LocalDate today) {
        Map<LocalDate, DayRow> map = new HashMap<>();
        jdbc.query("""
                SELECT DATE(created_at), COUNT(*), SUM(pay_amount) FROM orders
                WHERE created_at >= ? AND paid_at IS NOT NULL GROUP BY DATE(created_at)
                """, rs -> {
            LocalDate date = rs.getObject(1, LocalDate.class);
            map.put(date, new DayRow(date, rs.getLong(2), rs.getLong(3)));
        }, today.minusDays(6));
        List<DayRow> list = new ArrayList<>();
        for (int i = 6; i >= 0; i--) list.add(map.getOrDefault(today.minusDays(i), new DayRow(today.minusDays(i), 0, 0)));
        return list;
    }

    private List<CategoryRow> categories(LocalDate today) {
        return jdbc.query("""
                SELECT t.name, SUM(i.pay_amount) a FROM orders o JOIN order_item i ON i.order_id = o.id JOIN product p ON p.id = i.product_id
                JOIN category c ON c.id = p.category_id JOIN category t ON t.id = c.parent_id
                WHERE o.created_at >= ? AND o.paid_at IS NOT NULL GROUP BY t.id, t.name ORDER BY a DESC
                """, (rs, i) -> new CategoryRow(rs.getString(1), rs.getLong(2)), today.minusDays(6));
    }

    private List<TopRow> top(LocalDate today) {
        return jdbc.query("""
                SELECT i.product_id, MAX(i.title), MAX(i.art), MAX(i.color), SUM(i.quantity) n, SUM(i.pay_amount) FROM orders o
                JOIN order_item i ON i.order_id = o.id
                WHERE o.created_at >= ? AND o.paid_at IS NOT NULL GROUP BY i.product_id ORDER BY n DESC LIMIT 8
                """, (rs, i) -> new TopRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getLong(5), rs.getLong(6)), today.minusDays(6));
    }
}
