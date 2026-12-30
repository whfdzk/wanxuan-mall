package com.wanxuan.shop.bench;

import com.wanxuan.shop.auth.TokenStore;
import com.wanxuan.shop.common.RedisKeys;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.seckill.SeckillCache;
import com.wanxuan.shop.seckill.SeckillPlanner;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 造实测数据。专用用户从 1000000 起，专用商品的品牌叫“实测专用”，和演示数据分得开，清理时也只删这些 */
@Component
@RequiredArgsConstructor
public class BenchData {
    private static final long FIRST_USER = 1_000_000;
    private static final String BRAND = "实测专用";
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final RedisKeys keys;
    private final TokenStore tokens;
    private final SeckillPlanner planner;
    private final SeckillCache cache;
    /** 造出来的登录凭证，用完要从 Redis 删掉 */
    private final List<String> madeTokens = new ArrayList<>();

    public record BenchUser(String token, long userId, long addressId) {
    }

    public record BenchItem(long productId, long skuId, Long itemId) {
    }

    public synchronized List<BenchUser> users(int count) {
        List<Object[]> users = new ArrayList<>(), addresses = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long id = FIRST_USER + i;
            users.add(new Object[]{id, "188%08d".formatted(i), "-", "实测" + i});
            addresses.add(new Object[]{id, id, "实测", "18800000000", "实测地址"});
        }
        jdbc.batchUpdate("INSERT IGNORE INTO user (id, phone, password_hash, nickname) VALUES (?,?,?,?)", users);
        jdbc.batchUpdate("INSERT IGNORE INTO address (id, user_id, name, phone, detail) VALUES (?,?,?,?,?)", addresses);
        List<BenchUser> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String token = tokens.create(FIRST_USER + i, "USER");
            madeTokens.add(keys.token(token));
            result.add(new BenchUser(token, FIRST_USER + i, FIRST_USER + i));
        }
        return result;
    }

    /** 没有通知搜索，所以搜不到它，知道编号才能买 */
    public synchronized BenchItem product(int stock) {
        jdbc.update("""
                INSERT INTO product (category_id, brand, title, subtitle, min_price, status) VALUES (11, ?, '实测专用商品', '', 9900, 'ON')
                """, BRAND);
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM product WHERE brand = ?", Long.class, BRAND);
        jdbc.update("INSERT INTO sku (product_id, spec_text, price, stock) VALUES (?, '默认', 9900, ?)", id, stock);
        Long skuId = jdbc.queryForObject("SELECT id FROM sku WHERE product_id = ?", Long.class, id);
        return new BenchItem(id, skuId, null);
    }

    public BenchItem seckill(int total) {
        BenchItem p = product(total);
        long eventId = planner.create("实测专用", Times.now().minusMinutes(1), Times.now().plusHours(1),
                List.of(new SeckillPlanner.ItemReq(p.skuId(), 990, total)));
        Long itemId = jdbc.queryForObject("SELECT id FROM seckill_item WHERE event_id = ?", Long.class, eventId);
        return new BenchItem(p.productId(), p.skuId(), itemId);
    }

    Map<String, Object> seckillReport(long itemId) {
        Map<String, Object> map = new LinkedHashMap<>(jdbc.queryForMap("SELECT total, stock FROM seckill_item WHERE id = ?", itemId));
        map.put("orders", jdbc.queryForObject("SELECT COUNT(*) FROM seckill_record WHERE item_id = ?", Integer.class, itemId));
        map.put("sameUser", jdbc.queryForObject("""
                SELECT COUNT(*) FROM (SELECT o.user_id FROM orders o JOIN order_item i ON i.order_id = o.id JOIN seckill_item s ON s.sku_id = i.sku_id
                WHERE s.id = ? AND o.type = 'SECKILL' AND o.status <> 'CLOSED' GROUP BY o.user_id HAVING COUNT(*) > 1) t""", Integer.class, itemId));
        map.put("redisStock", cache.stock(itemId));
        map.put("pending", cache.pending(itemId));
        return map;
    }

    Map<String, Object> skuReport(long skuId) {
        Map<String, Object> map = new LinkedHashMap<>(jdbc.queryForMap("SELECT stock, sold FROM sku WHERE id = ?", skuId));
        map.putAll(jdbc.queryForMap("""
                SELECT COALESCE(SUM(IF(o.status <> 'CLOSED', i.quantity - IF(o.status IN ('PAID', 'REFUNDED'), i.refunded_qty, 0), 0)), 0) AS held,
                       SUM(o.status = 'CLOSED') AS closed,
                       SUM(o.status = 'CLOSED' AND o.paid_at IS NOT NULL) AS paidButClosed,
                       COALESCE(ROUND(AVG(IF(o.status = 'CLOSED', TIMESTAMPDIFF(MICROSECOND, o.expire_at, o.closed_at), NULL)) / 1000), 0) AS avgLateMs,
                       COALESCE(ROUND(MAX(IF(o.status = 'CLOSED', TIMESTAMPDIFF(MICROSECOND, o.expire_at, o.closed_at), NULL)) / 1000), 0) AS maxLateMs
                FROM orders o JOIN order_item i ON i.order_id = o.id WHERE i.sku_id = ?""", skuId));
        return map;
    }

    void breakStock(long itemId, int stock) {
        redis.opsForValue().set(keys.seckillStock(itemId), String.valueOf(stock));
    }

    public synchronized void cleanup() {
        for (int i = 0; i < madeTokens.size(); i += 1000) redis.delete(madeTokens.subList(i, Math.min(madeTokens.size(), i + 1000)));
        madeTokens.clear();
        String mine = "(SELECT id FROM product WHERE brand = '" + BRAND + "')";
        for (Long id : jdbc.queryForList("SELECT id FROM seckill_item WHERE product_id IN " + mine, Long.class)) cache.forget(id);
        jdbc.update("DELETE FROM seckill_event WHERE id IN (SELECT event_id FROM seckill_item WHERE product_id IN " + mine + ")");
        jdbc.update("DELETE FROM seckill_record WHERE item_id IN (SELECT id FROM seckill_item WHERE product_id IN " + mine + ")");
        jdbc.update("DELETE FROM seckill_item WHERE product_id IN " + mine);
        // 专用用户的密码栏是一个横杠，真的注册用户不可能是它，绝不会误删
        String users = "(SELECT id FROM user WHERE id >= " + FIRST_USER + " AND password_hash = '-')";
        for (String table : List.of("payment", "refund", "order_log", "order_item")) {
            jdbc.update("DELETE FROM " + table + " WHERE order_id IN (SELECT id FROM orders WHERE user_id IN " + users + ")");
        }
        for (String table : List.of("orders", "address", "cart_item", "user_coupon")) jdbc.update("DELETE FROM " + table + " WHERE user_id IN " + users);
        jdbc.update("DELETE FROM user WHERE id >= ? AND password_hash = '-'", FIRST_USER);
        jdbc.update("DELETE FROM stock_log WHERE sku_id IN (SELECT id FROM sku WHERE product_id IN " + mine + ")");
        jdbc.update("DELETE FROM sku WHERE product_id IN " + mine);
        jdbc.update("DELETE FROM product WHERE brand = ?", BRAND);
        // 编号从大数退回来，以后真的注册用户还是接着原来的编号往下排
        jdbc.execute("ALTER TABLE user AUTO_INCREMENT = 1");
    }
}
