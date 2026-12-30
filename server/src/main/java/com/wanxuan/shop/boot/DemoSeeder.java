package com.wanxuan.shop.boot;

import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Category;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 第一次启动时造类目、商品、规格、评价和一批老订单。几十万行，用批量插入，一分钟以内 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoSeeder {
    private static final int BATCH = 1000, REVIEWED = 4000, ORDERS = 6000, FIRST_USER = 101, USERS = 60;
    private final JdbcTemplate jdbc;
    private final AppProps props;
    private final Categories categories;
    private final JsonMapper json;

    public void seedIfEmpty() {
        if (count("category") == 0) {
            for (Category c : Catalog.categories()) {
                jdbc.update("INSERT INTO category (id, parent_id, name, art, sort) VALUES (?,?,?,?,?)",
                        c.getId(), c.getParentId(), c.getName(), c.getArt(), c.getSort());
            }
            categories.forget();
        }
        if (count("product") > 0) return;
        long start = System.currentTimeMillis();
        products(props.getDemoProducts());
        reviews();
        orders();
        log.info("造了 {} 个商品，用了 {} 毫秒", props.getDemoProducts(), System.currentTimeMillis() - start);
    }

    private long count(String table) {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return n == null ? 0 : n;
    }

    private void products(int total) {
        List<Object[]> products = new ArrayList<>(), skus = new ArrayList<>();
        LocalDateTime now = Times.now();
        for (int no = 1; no <= total; no++) {
            ProductFactory.Draft d = ProductFactory.make(no);
            products.add(new Object[]{no, d.leaf().id(), d.brand(), d.title(), d.subtitle(), Csv.join(d.colors()),
                    json.writeValueAsString(d.attrs()), Csv.join(d.specNames()), d.minPrice(), d.sales(), d.score(), now.minusDays(no % 300)});
            for (ProductFactory.SkuDraft s : d.skus()) skus.add(new Object[]{no, s.specText(), s.color(), s.price(), s.stock()});
            if (no % BATCH == 0 || no == total) {
                jdbc.batchUpdate("""
                        INSERT INTO product (id, category_id, brand, title, subtitle, colors, attrs, spec_names, min_price, sales, score, created_at)
                        VALUES (?,?,?,?,?,?,?,?,?,?,?,?)""", products);
                jdbc.batchUpdate("INSERT INTO sku (product_id, spec_text, color, price, stock) VALUES (?,?,?,?,?)", skus);
                products.clear();
                skus.clear();
            }
        }
    }

    /** 给卖得最好的几千个商品写评价。好话坏话都从底稿里挑，分数和内容对得上 */
    private void reviews() {
        Random r = new Random(7);
        List<Object[]> rows = new ArrayList<>(), counts = new ArrayList<>();
        List<long[]> top = jdbc.query("SELECT id, category_id FROM product ORDER BY sales DESC LIMIT " + REVIEWED,
                (rs, i) -> new long[]{rs.getLong(1), rs.getLong(2)});
        for (long[] p : top) {
            Catalog.Leaf leaf = Catalog.leaf(p[1]);
            int n = 6 + r.nextInt(12), sum = 0;
            for (int i = 0; i < n; i++) {
                int dice = r.nextInt(100);
                int score = dice < 58 ? 5 : dice < 80 ? 4 : dice < 88 ? 3 : dice < 95 ? 2 : 1;
                sum += score;
                rows.add(new Object[]{p[0], "逛友" + (1000 + r.nextInt(9000)), score, ReviewText.write(leaf, score, r),
                        Times.now().minusDays(r.nextInt(180)).minusMinutes(r.nextInt(1440))});
            }
            counts.add(new Object[]{n, Math.round(sum * 10.0 / n) / 10.0, p[0]});
        }
        for (int i = 0; i < rows.size(); i += BATCH) {
            jdbc.batchUpdate("INSERT INTO review (product_id, nickname, score, content, created_at) VALUES (?,?,?,?,?)",
                    rows.subList(i, Math.min(rows.size(), i + BATCH)));
        }
        jdbc.batchUpdate("UPDATE product SET review_count = ?, score = ? WHERE id = ?", counts);
    }

    /** 最近 7 天的老订单，管理端首页才有曲线可看。都是已完成的，不占库存 */
    private void orders() {
        Random r = new Random(9);
        List<Object[]> users = new ArrayList<>();
        // 密码栏不是合法的加密结果，这批人只用来凑数据，登录不了
        for (int i = 0; i < USERS; i++) users.add(new Object[]{FIRST_USER + i, "137%08d".formatted(i + 1), "-", "逛友" + (i + 1)});
        jdbc.batchUpdate("INSERT IGNORE INTO user (id, phone, password_hash, nickname) VALUES (?,?,?,?)", users);
        List<Object[]> orders = new ArrayList<>(), items = new ArrayList<>();
        List<Object[]> goods = jdbc.query("""
                SELECT s.id, s.product_id, p.title, s.spec_text, s.color, c.art, s.price FROM (SELECT id, title, category_id FROM product ORDER BY sales DESC LIMIT 800) p
                JOIN category c ON c.id = p.category_id JOIN sku s ON s.product_id = p.id""", (rs, i) -> new Object[]{
                rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getInt(7)});
        for (long id = 1; id <= ORDERS; id++) {
            Object[] g = goods.get((int) (goods.size() * Math.pow(r.nextDouble(), 2)));
            int qty = 1 + r.nextInt(2), pay = (int) g[6] * qty;
            LocalDateTime at = LocalDate.now().minusDays(r.nextInt(7)).atTime(7 + r.nextInt(16), r.nextInt(60));
            if (at.isAfter(Times.now())) at = at.minusDays(1 + r.nextInt(6));
            orders.add(new Object[]{id, "GDEMO" + id, "demo-" + id, FIRST_USER + r.nextInt(USERS), pay, pay, at.plusMinutes(15), at, at.plusMinutes(1), at.plusHours(5), at.plusDays(2)});
            items.add(new Object[]{id, g[1], g[0], g[2], g[3], g[4], g[5], g[6], qty, pay, pay});
        }
        jdbc.batchUpdate("""
                INSERT INTO orders (id, order_no, request_id, user_id, status, origin_amount, discount, pay_amount, receiver, expire_at, created_at, paid_at, shipped_at, done_at)
                VALUES (?,?,?,?,'DONE',?,0,?,'演示订单',?,?,?,?,?)""", orders);
        jdbc.batchUpdate("""
                INSERT INTO order_item (order_id, product_id, sku_id, title, spec_text, color, art, price, quantity, origin, pay_amount)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)""", items);
    }
}
