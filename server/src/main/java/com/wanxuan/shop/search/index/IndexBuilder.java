package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.Tokenizer;

import java.time.LocalDateTime;

/** 从零建一份索引：把商品一件件喂进来，最后 build */
public final class IndexBuilder {
    private final Dictionary dictionary;
    private final Brands brands = new Brands();
    private final SegmentBuilder segment;
    private final Suggestions.Counter suggestions = new Suggestions.Counter();
    private final long startedAt = System.nanoTime();

    public IndexBuilder(Dictionary dictionary) {
        this(dictionary, false);
    }

    public IndexBuilder(Dictionary dictionary, boolean titleOnly) {
        this.dictionary = dictionary;
        this.segment = new SegmentBuilder(new Tokenizer(dictionary), brands, titleOnly);
    }

    public void add(SearchDoc doc) {
        segment.add(doc);
        suggestions.add(doc);
    }

    public Snapshot build(Meta.Stamp stamp) {
        Segment main = segment.build();
        Suggestions done = suggestions.build(main, dictionary.allNouns());
        long ms = (System.nanoTime() - startedAt) / 1_000_000;
        return Snapshot.fresh(dictionary, brands, done, new Meta(stamp, ms, LocalDateTime.now().withNano(0)), main);
    }
}
