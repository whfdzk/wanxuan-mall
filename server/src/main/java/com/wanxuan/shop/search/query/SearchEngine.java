package com.wanxuan.shop.search.query;

import com.wanxuan.shop.search.Facets;
import com.wanxuan.shop.search.SearchQuery;
import com.wanxuan.shop.search.SearchResult;
import com.wanxuan.shop.search.index.Columns;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.text.Synonyms;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 在一份索引上搜索：找 → 筛 → 排 → 取一页。第二、三版都在这里，区别是怎么找、怎么打分。
 * 索引和同义词都是建好就不变的，这个对象也就不变；它们变了，外面换一个新的 SearchEngine。
 */
public final class SearchEngine {
    /** 销量最多让得分涨三成：同样相关时卖得多的在前，但盖不过相关度 */
    private static final double SALES_BOOST = 0.3;
    private static final int SALES_FULL_DIGITS = 5;
    /** 比单个词的得分大得多，保证多命中一个词的一定排在前面 */
    private static final float PER_WORD = 200;

    private final Snapshot index;
    private final QueryParser parser;
    private final Synonyms synonyms;
    private final ShopView shop;

    public SearchEngine(Snapshot index, Synonyms synonyms, ShopView shop) {
        this.index = index;
        this.synonyms = synonyms;
        this.shop = shop;
        this.parser = new QueryParser(index.dictionary(), synonyms);
    }

    public SearchEngine withSynonyms(Synonyms changed) {
        return new SearchEngine(index, changed, shop);
    }

    public SearchEngine withIndex(Snapshot changed) {
        return new SearchEngine(changed, synonyms, shop);
    }

    public Snapshot index() {
        return index;
    }

    /** @param categories 要限定的类目，已经带上了下级；空的就是不限 */
    public SearchResult search(int version, SearchQuery q, Set<Long> categories) {
        long start = System.nanoTime();
        FilterPass filter = new FilterPass(index, q, categories, shop);
        TopDocs top = new TopDocs(Math.min(q.page() * q.size(), index.size()));
        if (version == 2) {
            int total = pick(q.q().isEmpty() ? everything() : new TitleMatcher(index).match(q.q()), q, filter, top);
            return new SearchResult(2, SearchResult.costMs(start), total, page(top, q), Facets.EMPTY, List.of(), List.of(), false);
        }
        List<QueryWord> words = parser.parse(q.q());
        RelevanceMatcher matcher = new RelevanceMatcher(index);
        int total = pick(q.q().isEmpty() ? everything() : matcher.match(words), q, filter, top);
        List<String> shown = words.stream().map(w -> parser.show(w.text())).toList();
        Facets facets = filter.facets();
        List<Long> ids = page(top, q);
        return new SearchResult(3, SearchResult.costMs(start), total, ids, facets, shown, matcher.expanded(), matcher.relaxed());
    }

    /** 没有搜索词就是逛类目，所有商品都算 */
    private Hits everything() {
        Hits all = new Hits(index.size());
        for (int doc = 0; doc < index.size(); doc++) if (index.alive(doc)) all.add(doc, 1, 0);
        return all;
    }

    private int pick(Hits hits, SearchQuery q, FilterPass filter, TopDocs top) {
        int total = 0;
        for (int i = 0; i < hits.size(); i++) {
            int doc = hits.doc(i);
            if (!filter.accept(doc)) continue;
            total++;
            top.offer(sortKey(q.sort(), hits, i, filter), doc);
        }
        return total;
    }

    /** 排序用的数，越大越靠前 */
    private int sortKey(String sort, Hits hits, int i, FilterPass filter) {
        int doc = hits.doc(i);
        return switch (sort) {
            case "sales" -> salesOf(doc);
            case "priceAsc" -> Integer.MAX_VALUE - filter.priceOf(doc);
            case "priceDesc" -> filter.priceOf(doc);
            // 正的 float 按二进制当整数比，大小顺序不变，这样三种排序都能用同一个 int
            default -> Float.floatToIntBits(hits.words(i) * PER_WORD + (float) score(hits.score(i), salesOf(doc)));
        };
    }

    /**
     * 销量先取对数：卖了 1 万件和 100 件，差的是 2 倍，不是 100 倍。
     * 第二版没有相关度，得分是 0，命中词数一样时就只看销量。
     */
    private static double score(float relevance, int sales) {
        double hot = Math.min(1, Math.log10(1 + Math.max(sales, 0)) / SALES_FULL_DIGITS);
        return relevance == 0 ? hot : relevance * (1 + SALES_BOOST * hot);
    }

    private int salesOf(int doc) {
        Columns c = index.columnsOf(doc);
        return c.sales()[index.rowOf(doc)];
    }

    private List<Long> page(TopDocs top, SearchQuery q) {
        int[] docs = top.drain();
        List<Long> ids = new ArrayList<>();
        for (int i = (q.page() - 1) * q.size(); i < docs.length && ids.size() < q.size(); i++) ids.add(index.id(docs[i]));
        return ids;
    }
}
