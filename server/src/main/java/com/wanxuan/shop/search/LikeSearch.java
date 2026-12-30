package com.wanxuan.shop.search;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 第一版：直接问数据库，标题里有没有这一整句话，按销量排。
 * 写起来最快，两个毛病：“红色 连衣裙”多打一个空格就搜不到；% 开头的 LIKE 用不上索引，商品一多就慢。
 */
@Component
@RequiredArgsConstructor
class LikeSearch {
    private final JdbcTemplate jdbc;

    SearchResult search(SearchQuery q, Set<Long> categories) {
        long start = System.nanoTime();
        ProductWhere where = ProductWhere.products(q, categories);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM product p WHERE " + where.sql(), Long.class, where.args());
        List<Long> ids = total == null || total == 0 ? List.of() : jdbc.queryForList("SELECT p.id FROM product p WHERE " + where.sql()
                + ProductWhere.orderBy(q.sort(), "p.min_price", "p.id") + ProductWhere.limit(q), Long.class, where.args());
        return SearchResult.plain(1, start, total == null ? 0 : total, ids);
    }
}
