package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.search.index.SearchDoc;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** 二十万行的临时表，测第一版的 LIKE 用。只在实测时建，测完删掉 */
@Component
@RequiredArgsConstructor
class BigTable {
    private static final int BATCH = 2000;
    private final JdbcTemplate jdbc;

    /** 索引和正式的商品表一样按销量建，才公平 */
    long fill(int count) {
        drop();
        jdbc.execute("CREATE TABLE bench_product (id BIGINT PRIMARY KEY, title VARCHAR(80) NOT NULL, sales INT NOT NULL, "
                + "KEY idx_sales (sales)) COMMENT '实测临时表，用完就删'");
        long start = System.nanoTime();
        List<Object[]> rows = new ArrayList<>(BATCH);
        for (long no = 1; no <= count; no++) {
            SearchDoc doc = DraftDocs.make(no);
            rows.add(new Object[]{no, doc.title(), doc.sales()});
            if (rows.size() < BATCH && no < count) continue;
            jdbc.batchUpdate("INSERT INTO bench_product (id, title, sales) VALUES (?, ?, ?)", rows);
            rows.clear();
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    /** 和第一版一样：先数一共几条，再取前 20 条 */
    long search(String q) {
        String like = "%" + q + "%";
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM bench_product WHERE title LIKE ?", Long.class, like);
        jdbc.queryForList("SELECT id FROM bench_product WHERE title LIKE ? ORDER BY sales DESC, id LIMIT 20", Long.class, like);
        return total == null ? 0 : total;
    }

    void drop() {
        jdbc.execute("DROP TABLE IF EXISTS bench_product");
    }
}
