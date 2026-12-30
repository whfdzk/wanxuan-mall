package com.wanxuan.shop.search.index;

import java.util.Map;

/** 一段建好的索引：倒排表加每件商品的数据。建好就不再改，所以多少人同时查都不用加锁 */
public final class Segment {
    private final Map<String, Posting> postings;
    private final Columns columns;
    private final long titleWords;

    public Segment(Map<String, Posting> postings, Columns columns) {
        this.postings = postings;
        this.columns = columns;
        long sum = 0;
        for (byte n : columns.titleWords()) sum += n;
        this.titleWords = sum;
    }

    public Map<String, Posting> postings() {
        return postings;
    }

    public Posting posting(String word) {
        return postings.get(word);
    }

    public Columns columns() {
        return columns;
    }

    public int size() {
        return columns.size();
    }

    /** 所有标题一共多少个词，用来算平均长度 */
    long titleWords() {
        return titleWords;
    }

    /** 数组占多少内存。词本身和对象头没算，词只有几千个，影响很小 */
    public long bytes() {
        long postingBytes = postings.values().stream().mapToLong(p -> p.size() * 5L).sum();
        return postingBytes + columns.bytes();
    }
}
