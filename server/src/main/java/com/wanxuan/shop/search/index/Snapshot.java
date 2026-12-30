package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Dictionary;

import java.util.BitSet;
import java.util.List;
import java.util.Map;

/**
 * 某一刻的整份索引，做好就不再改。
 * <p>
 * 查询和更新怎么不打架：更新的人做一份新的 Snapshot，做完把引用一换；查询的人开头拿到哪份，就一直用哪份。
 * 不用读写锁，是因为查询远多于更新，读写锁在更新那一刻会让所有查询一起等。
 * 代价是每次更新要抄一点东西，所以把索引分成两段：大的一段（main）几乎不动，刚改过的商品放在小的一段（recent）里，
 * 每次只重做小的那段。商品的序号两段连着排：main 是 0 到 n-1，recent 从 n 开始。
 *
 * @param dead       main 里作废的商品（改过或下架了）
 * @param recentDocs recent 是照着它们建的，下次更新时要用
 */
public record Snapshot(Dictionary dictionary, Brands brands, Suggestions suggestions, Meta meta,
                       Segment main, BitSet dead, Segment recent, List<SearchDoc> recentDocs) {

    /** 刚建好、还没有任何改动的索引 */
    public static Snapshot fresh(Dictionary dictionary, Brands brands, Suggestions suggestions, Meta meta, Segment main) {
        Segment empty = new Segment(Map.of(), Columns.ofSize(0));
        return new Snapshot(dictionary, brands, suggestions, meta, main, new BitSet(), empty, List.of());
    }

    public Snapshot withMeta(Meta changed) {
        return new Snapshot(dictionary, brands, suggestions, changed, main, dead, recent, recentDocs);
    }

    public interface Visitor {
        void visit(int doc, int fields);
    }

    /** 挨个看有这个词的商品，序号从小到大，作废的跳过 */
    public void scan(String word, Visitor visitor) {
        Posting old = main.posting(word);
        if (old != null) {
            for (int i = 0; i < old.size(); i++) {
                if (!dead.get(old.docs()[i])) visitor.visit(old.docs()[i], old.fields()[i]);
            }
        }
        Posting now = recent.posting(word);
        if (now != null) {
            for (int i = 0; i < now.size(); i++) visitor.visit(main.size() + now.docs()[i], now.fields()[i]);
        }
    }

    /** 有这个词的商品最多有几件，只用来估数组开多大 */
    public int atMost(String word) {
        Posting old = main.posting(word), now = recent.posting(word);
        return (old == null ? 0 : old.size()) + (now == null ? 0 : now.size());
    }

    public int size() {
        return main.size() + recent.size();
    }

    public boolean alive(int doc) {
        return !dead.get(doc);
    }

    public int live() {
        return size() - dead.cardinality();
    }

    public int terms() {
        long added = recent.postings().keySet().stream().filter(w -> main.posting(w) == null).count();
        return main.postings().size() + (int) added;
    }

    public float averageTitleWords() {
        return size() == 0 ? 1 : (float) (main.titleWords() + recent.titleWords()) / size();
    }

    public long bytes() {
        return main.bytes() + recent.bytes();
    }

    /** 这件商品在哪一段 */
    public Columns columnsOf(int doc) {
        return doc < main.size() ? main.columns() : recent.columns();
    }

    /** 这件商品在那一段里排第几 */
    public int rowOf(int doc) {
        return doc < main.size() ? doc : doc - main.size();
    }

    public long id(int doc) {
        return columnsOf(doc).ids()[rowOf(doc)];
    }
}
