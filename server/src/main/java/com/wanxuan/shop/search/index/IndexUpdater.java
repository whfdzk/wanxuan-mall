package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Tokenizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 商品变了怎么改索引：旧的标记作废，新的放进小的那段；攒多了就合并。全都返回新的 Snapshot，不动旧的 */
public final class IndexUpdater {
    /** 小的那段每次更新都整个重做，太大就慢了，到这个数就并进大的那段 */
    static final int MAX_RECENT = 300;
    /** 作废的超过五分之一，占着内存又拖慢查询，也该合并了 */
    static final int DEAD_RATIO = 5;

    private IndexUpdater() {
    }

    /**
     * @param changed 改过或新上架的商品
     * @param gone    下架或删掉的商品编号
     */
    public static Snapshot apply(Snapshot old, List<SearchDoc> changed, Collection<Long> gone) {
        Set<Long> replaced = changed.stream().map(SearchDoc::id).collect(Collectors.toSet());
        replaced.addAll(gone);

        List<SearchDoc> docs = new ArrayList<>();
        for (SearchDoc d : old.recentDocs()) if (!replaced.contains(d.id())) docs.add(d);
        docs.addAll(changed);

        Brands brands = old.brands().copy();
        SegmentBuilder builder = new SegmentBuilder(new Tokenizer(old.dictionary()), brands);
        docs.forEach(builder::add);
        Snapshot next = new Snapshot(old.dictionary(), brands, old.suggestions(), old.meta(), old.main(),
                markDead(old, replaced), builder.build(), List.copyOf(docs));

        boolean tooMany = docs.size() > MAX_RECENT || next.dead().cardinality() * DEAD_RATIO > next.main().size();
        return tooMany ? merge(next) : next;
    }

    private static BitSet markDead(Snapshot old, Set<Long> replaced) {
        BitSet dead = (BitSet) old.dead().clone();
        long[] wanted = replaced.stream().mapToLong(Long::longValue).sorted().toArray();
        long[] ids = old.main().columns().ids();
        // 从头找到尾只是比一遍数字，很快，不值得再多存一张“编号 → 序号”的表
        for (int i = 0; i < ids.length; i++) if (Arrays.binarySearch(wanted, ids[i]) >= 0) dead.set(i);
        return dead;
    }

    /** 两段并成一段，扔掉作废的。词不用重新切，只是把序号改一改 */
    public static Snapshot merge(Snapshot s) {
        int[] moveTo = new int[s.main().size()];
        int live = 0;
        for (int i = 0; i < moveTo.length; i++) moveTo[i] = s.dead().get(i) ? -1 : live++;

        Map<String, Posting> postings = new HashMap<>(s.main().postings().size() * 2);
        for (var e : s.main().postings().entrySet()) {
            Posting merged = mergeOne(e.getValue(), moveTo, s.recent().posting(e.getKey()), live);
            if (merged.size() > 0) postings.put(e.getKey(), merged);
        }
        for (var e : s.recent().postings().entrySet()) {
            if (s.main().posting(e.getKey()) == null) postings.put(e.getKey(), mergeOne(null, moveTo, e.getValue(), live));
        }

        Columns columns = Columns.ofSize(live + s.recent().size());
        for (int i = 0; i < moveTo.length; i++) if (moveTo[i] >= 0) columns.copy(moveTo[i], s.main().columns(), i);
        for (int i = 0; i < s.recent().size(); i++) columns.copy(live + i, s.recent().columns(), i);
        return Snapshot.fresh(s.dictionary(), s.brands(), s.suggestions(), s.meta(), new Segment(postings, columns));
    }

    private static Posting mergeOne(Posting old, int[] moveTo, Posting now, int live) {
        Posting.Growing merged = new Posting.Growing((old == null ? 0 : old.size()) + (now == null ? 0 : now.size()));
        if (old != null) {
            for (int i = 0; i < old.size(); i++) {
                int doc = moveTo[old.docs()[i]];
                if (doc >= 0) merged.add(doc, old.fields()[i]);
            }
        }
        if (now != null) for (int i = 0; i < now.size(); i++) merged.add(live + now.docs()[i], now.fields()[i]);
        return merged.done();
    }
}
