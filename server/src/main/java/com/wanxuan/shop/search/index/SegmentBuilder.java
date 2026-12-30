package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Tokenizer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 一件一件地加商品，最后得到一段索引 */
public final class SegmentBuilder {
    private final Tokenizer tokenizer;
    private final Brands brands;
    private final boolean titleOnly;
    private final Map<String, Posting.Growing> postings = new HashMap<>();
    /** 颜色、材质这些值翻来覆去就几百种，切过一次就记住 */
    private final Map<String, List<String>> cutBefore = new HashMap<>();
    private Columns columns = Columns.ofSize(1024);
    private int size;

    public SegmentBuilder(Tokenizer tokenizer, Brands brands) {
        this(tokenizer, brands, false);
    }

    /** titleOnly：只索引标题，实测时用来单独量第二版的索引有多大 */
    public SegmentBuilder(Tokenizer tokenizer, Brands brands, boolean titleOnly) {
        this.tokenizer = tokenizer;
        this.brands = brands;
        this.titleOnly = titleOnly;
    }

    public void add(SearchDoc doc) {
        if (size == columns.size()) columns = columns.resize(size + (size >> 1));
        List<String> titleWords = tokenizer.all(doc.title());
        Map<String, Integer> places = new HashMap<>();
        mark(places, titleWords, Field.TITLE);
        if (!titleOnly) markOthers(places, doc);
        places.forEach((word, mask) -> postings.computeIfAbsent(word, k -> new Posting.Growing(8)).add(size, mask));
        fillColumns(doc, titleWords.size());
        size++;
    }

    private void markOthers(Map<String, Integer> places, SearchDoc doc) {
        mark(places, cut(doc.category()), Field.CATEGORY);
        mark(places, cut(doc.topCategory()), Field.CATEGORY);
        mark(places, cut(doc.brand()), Field.BRAND);
        doc.colors().forEach(c -> mark(places, cut(c), Field.COLOR));
        for (String value : doc.attrs().values()) {
            mark(places, cut(value), Field.ATTR);
            // 男女都能穿的，搜“男士”“女士”都应该出来
            if (value.equals("通用")) mark(places, List.of("男士", "女士"), Field.ATTR);
        }
    }

    private List<String> cut(String value) {
        return cutBefore.computeIfAbsent(value, tokenizer::all);
    }

    private static void mark(Map<String, Integer> places, List<String> words, int field) {
        for (String word : words) places.merge(word, field, (a, b) -> a | b);
    }

    private void fillColumns(SearchDoc doc, int titleWords) {
        columns.ids()[size] = doc.id();
        columns.categories()[size] = doc.categoryId();
        columns.brands()[size] = brands.codeOrAdd(doc.brand());
        columns.colors()[size] = (short) ColorBits.of(doc.colors());
        columns.prices()[size] = doc.price();
        columns.sales()[size] = doc.sales();
        columns.titleWords()[size] = (byte) Math.min(titleWords, 127);
    }

    public Segment build() {
        Map<String, Posting> done = new HashMap<>(postings.size() * 2);
        // 裁一个、放掉一个，免得裁剪时两份同时占着内存
        for (var it = postings.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            done.put(e.getKey(), e.getValue().done());
            it.remove();
        }
        return new Segment(done, columns.resize(size));
    }
}
