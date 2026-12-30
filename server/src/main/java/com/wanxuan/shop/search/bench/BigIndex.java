package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.search.SearchQuery;
import com.wanxuan.shop.search.SearchResult;
import com.wanxuan.shop.search.index.IndexBuilder;
import com.wanxuan.shop.search.index.IndexFile;
import com.wanxuan.shop.search.index.Meta;
import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.query.SearchEngine;
import com.wanxuan.shop.search.query.ShopView;
import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.Synonyms;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** 二三十万件商品的索引，单独放着，和正在用的那份互不影响。测完要扔掉，不然一直占着内存 */
final class BigIndex {
    private static final double MB = 1024 * 1024;
    private final int version;
    private final SearchEngine engine;
    final Report report;

    /**
     * @param makeMs  造假商品花的时间，不算在建索引里
     * @param buildMs 分词加建倒排表
     * @param heapMb  堆内存实际多用了多少
     * @param arrayMb 其中倒排表和商品数据的数组占多少
     */
    record Report(int version, int docs, int terms, long makeMs, long buildMs, double heapMb, double arrayMb, double fileMb,
                  long saveMs, long loadMs) {
    }

    BigIndex(int version, int count, Dictionary dictionary, Synonyms synonyms, Path file) throws IOException {
        this.version = version;
        long before = usedAfterGc(), made = 0, indexed = 0;
        IndexBuilder builder = new IndexBuilder(dictionary, version == 2);
        for (long no = 1; no <= count; no++) {
            long t0 = System.nanoTime();
            SearchDoc doc = DraftDocs.make(no);
            long t1 = System.nanoTime();
            builder.add(doc);
            made += t1 - t0;
            indexed += System.nanoTime() - t1;
        }
        long t = System.nanoTime();
        Snapshot index = builder.build(new Meta.Stamp(count, LocalDateTime.now(), count));
        indexed += System.nanoTime() - t;
        builder = null;
        double heapMb = (usedAfterGc() - before) / MB;
        this.engine = new SearchEngine(index, synonyms, new PlainShop());

        t = System.nanoTime();
        IndexFile.save(index, file);
        long saveMs = since(t);
        double fileMb = Files.size(file) / MB;
        t = System.nanoTime();
        IndexFile.load(file);
        long loadMs = since(t);
        Files.delete(file);
        this.report = new Report(version, index.live(), index.terms(), made / 1_000_000, indexed / 1_000_000, round(heapMb),
                round(index.bytes() / MB), round(fileMb), saveMs, loadMs);
    }

    SearchResult search(String q) {
        return engine.search(version, SearchQuery.of(q, 20), Set.of());
    }

    private static long since(long nano) {
        return (System.nanoTime() - nano) / 1_000_000;
    }

    /** 请虚拟机先收一次垃圾再看用了多少，这个数是估的，和数组大小对照着看 */
    private static long usedAfterGc() {
        System.gc();
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }

    private static double round(double mb) {
        return Math.round(mb * 10) / 10.0;
    }

    /** 假商品不参加活动 */
    static final class PlainShop implements ShopView {
        @Override
        public int finalPrice(long productId, int categoryId, int price) {
            return price;
        }

        @Override
        public String categoryName(int categoryId) {
            List<Catalog.Leaf> leaves = Catalog.leaves();
            return leaves.stream().filter(l -> l.id() == categoryId).map(Catalog.Leaf::name).findFirst().orElse("");
        }
    }
}
