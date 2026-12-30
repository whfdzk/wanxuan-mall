package com.wanxuan.shop.search;

import java.util.List;

/** 筛选栏里每个选项后面的数字 */
public record Facets(List<CategoryCount> categories, List<NameCount> brands, List<NameCount> colors,
                     List<PriceCount> prices) {
    public static final Facets EMPTY = new Facets(List.of(), List.of(), List.of(), List.of());

    public record CategoryCount(long id, String name, int count) {
    }

    public record NameCount(String name, int count) {
    }

    /** max 是 null 表示不封顶 */
    public record PriceCount(int min, Integer max, String label, int count) {
    }
}
