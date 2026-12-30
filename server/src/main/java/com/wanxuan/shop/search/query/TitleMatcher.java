package com.wanxuan.shop.search.query;

import com.wanxuan.shop.search.index.Field;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.text.Tokenizer;

/** 第二版怎么找：只看标题，命中任何一个词都算找到，命中得多的排前面 */
final class TitleMatcher {
    private final Snapshot index;

    TitleMatcher(Snapshot index) {
        this.index = index;
    }

    Hits match(String q) {
        Hits all = new Hits(0);
        for (String word : new Tokenizer(index.dictionary()).longest(q)) {
            Hits hits = new Hits(index.atMost(word));
            index.scan(word, (doc, fields) -> {
                if ((fields & Field.TITLE) != 0) hits.add(doc, 0, 1);
            });
            all = Hits.either(all, hits);
        }
        return all;
    }
}
