package com.wanxuan.shop.search;

import java.util.List;

/**
 * 一次搜索的全部条件，不限的填 null 或空列表。
 *
 * @param colors 颜色大类
 * @param sort   default 综合 / sales 销量 / priceAsc / priceDesc
 * @param page   从 1 数
 */
public record SearchQuery(String q, Long categoryId, List<String> brands, List<String> colors, Integer priceMin,
                          Integer priceMax, String sort, int page, int size) {
    public SearchQuery {
        q = q == null ? "" : q.trim();
        brands = brands == null ? List.of() : List.copyOf(brands);
        colors = colors == null ? List.of() : List.copyOf(colors);
        sort = sort == null || sort.isBlank() ? "default" : sort;
        page = Math.max(page, 1);
        size = Math.max(size, 1);
    }

    /** 只有一句话，其他都不限 */
    public static SearchQuery of(String q, int size) {
        return new SearchQuery(q, null, null, null, null, null, null, 1, size);
    }
}
