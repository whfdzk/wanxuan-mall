package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.search.SearchResult;
import com.wanxuan.shop.search.index.SearchDoc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 给一次搜索打分 */
public final class Judge {
    private static final int TOP = 10;

    private Judge() {
    }

    /**
     * @param should   该找到的一共有几件
     * @param total    搜出来几件
     * @param found    搜出来的里面对的有几件
     * @param top      前 10 条的满分。该找到的不到 10 件时，满分就是那个数
     * @param topRight 前 10 条里对的有几条
     */
    public record Score(String q, int should, int total, int found, int top, int topRight, boolean relaxed) {
    }

    /** @param result 要一次拿回全部结果，不分页 */
    public static Score score(String q, Want want, SearchResult result, List<SearchDoc> all) {
        Set<Long> right = new HashSet<>();
        for (SearchDoc p : all) if (want.right(p)) right.add(p.id());
        int found = 0, topRight = 0;
        for (int i = 0; i < result.ids().size(); i++) {
            if (!right.contains(result.ids().get(i))) continue;
            found++;
            if (i < TOP) topRight++;
        }
        return new Score(q, right.size(), result.ids().size(), found, Math.min(TOP, right.size()), topRight, result.relaxed());
    }
}
