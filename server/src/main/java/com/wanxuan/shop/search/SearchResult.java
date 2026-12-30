package com.wanxuan.shop.search;

import java.util.List;

/**
 * @param words    搜索词切成了哪几个
 * @param expanded 哪个词用了同义词，都换成了什么
 * @param relaxed  没有商品命中全部的词，放宽成了只命中一部分
 */
public record SearchResult(int version, double costMs, long total, List<Long> ids, Facets facets, List<String> words,
                           List<Expanded> expanded, boolean relaxed) {
    /** 第一、二版没有后面那几样 */
    static SearchResult plain(int version, long startedAt, long total, List<Long> ids) {
        return new SearchResult(version, costMs(startedAt), total, ids, Facets.EMPTY, List.of(), List.of(), false);
    }

    /** 从 startedAt（System.nanoTime）到现在多少毫秒，留两位小数 */
    public static double costMs(long startedAt) {
        return Math.round((System.nanoTime() - startedAt) / 10_000.0) / 100.0;
    }
}
