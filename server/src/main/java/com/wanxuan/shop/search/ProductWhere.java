package com.wanxuan.shop.search;

import com.wanxuan.shop.product.Colors;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** 把搜索条件拼成 SQL 的 WHERE，两个直接查数据库的老做法共用。值都用 ? 传，不拼进 SQL，防注入 */
final class ProductWhere {
    private final StringBuilder sql;
    private final List<Object> args = new ArrayList<>();

    private ProductWhere(String start) {
        sql = new StringBuilder(start);
    }

    /** 一件商品一行：表别名 p */
    static ProductWhere products(SearchQuery q, Set<Long> categories) {
        ProductWhere w = new ProductWhere("p.status = 'ON'").common(q, categories).price("p.min_price", q);
        List<String> colors = concrete(q.colors());
        if (colors.isEmpty()) return w;
        // colors 这一列是“酒红,黑色”，只能一种一种地找
        w.sql.append(" AND (").append(String.join(" OR ", Collections.nCopies(colors.size(), "FIND_IN_SET(?, p.colors)"))).append(")");
        w.args.addAll(colors);
        return w;
    }

    /** 一种规格一行：再加上 sku 表，别名 s */
    static ProductWhere skus(SearchQuery q, Set<Long> categories) {
        return new ProductWhere("p.status = 'ON' AND s.status = 'ON'").common(q, categories).price("s.price", q)
                .in("s.color", concrete(q.colors()));
    }

    private ProductWhere common(SearchQuery q, Set<Long> categories) {
        if (!q.q().isEmpty()) and("p.title LIKE ?", like(q.q()));
        return in("p.category_id", categories).in("p.brand", q.brands());
    }

    private ProductWhere price(String column, SearchQuery q) {
        if (q.priceMin() != null) and(column + " >= ?", q.priceMin());
        if (q.priceMax() != null) and(column + " <= ?", q.priceMax());
        return this;
    }

    private void and(String condition, Object arg) {
        sql.append(" AND ").append(condition);
        args.add(arg);
    }

    private ProductWhere in(String column, Collection<?> values) {
        if (values.isEmpty()) return this;
        sql.append(" AND ").append(column).append(" IN (").append(String.join(",", Collections.nCopies(values.size(), "?"))).append(")");
        args.addAll(values);
        return this;
    }

    private static List<String> concrete(List<String> families) {
        return families.stream().flatMap(f -> Colors.FAMILIES.getOrDefault(f, List.of(f)).stream()).toList();
    }

    /** % 和 _ 在 LIKE 里有特殊意思。用户真的输入了，要当普通字符找 */
    static String like(String text) {
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    static String orderBy(String sort, String priceColumn, String idColumn) {
        return " ORDER BY " + switch (sort) {
            case "priceAsc" -> priceColumn + " ASC";
            case "priceDesc" -> priceColumn + " DESC";
            default -> "p.sales DESC";
        } + ", " + idColumn;
    }

    static String limit(SearchQuery q) {
        return " LIMIT " + (long) (q.page() - 1) * q.size() + "," + q.size();
    }

    String sql() {
        return sql.toString();
    }

    Object[] args() {
        return args.toArray();
    }
}
