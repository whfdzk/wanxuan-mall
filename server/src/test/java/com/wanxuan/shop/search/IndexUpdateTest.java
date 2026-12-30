package com.wanxuan.shop.search;

import com.wanxuan.shop.search.index.IndexFile;
import com.wanxuan.shop.search.index.IndexUpdater;
import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.query.SearchEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("增量更新和落盘")
class IndexUpdateTest {
    private static final List<String> QUERIES = List.of("红色连衣裙", "短袖", "南麓 显瘦 裙子", "黑色降噪耳机", "杯子", "",
            "新来的荧光腰带", "rgb键盘", "红色降噪绘本");

    /** 同样的商品，不管索引是怎么得来的，搜出来都该一样。得分一样时先后可能不同，所以只比有哪些 */
    private static void assertSame(Snapshot a, Snapshot b) throws IOException {
        assertThat(a.live()).isEqualTo(b.live());
        SearchEngine left = Samples.engine(a), right = Samples.engine(b);
        for (String q : QUERIES) {
            SearchResult x = left.search(3, SearchQuery.of(q, 5000), Set.of());
            SearchResult y = right.search(3, SearchQuery.of(q, 5000), Set.of());
            assertThat(x.ids()).as(q).containsExactlyInAnyOrderElementsOf(y.ids());
            assertThat(x.facets()).as(q).isEqualTo(y.facets());
            assertThat(x.relaxed()).as(q).isEqualTo(y.relaxed());
        }
    }

    @Test
    void 改标题下架上新_和从头重建的结果一样() throws IOException {
        Map<Long, SearchDoc> now = new HashMap<>();
        Samples.drafts(2000).forEach(d -> now.put(d.id(), d));
        Snapshot index = Samples.index(List.copyOf(now.values()));
        // 一共 900 次改动，中间会自动合并好几次
        for (int i = 1; i <= 900; i++) {
            long id = i * 7 % 2100 + 1;
            if (i % 3 == 0) {
                now.remove(id);
                index = IndexUpdater.apply(index, List.of(), List.of(id));
            } else {
                SearchDoc changed = Samples.doc(id, "帽子", "新品牌" + i % 5, "新来的荧光腰带" + i, "黑色", "防晒", 100 + i, i);
                now.put(id, changed);
                index = IndexUpdater.apply(index, List.of(changed), List.of());
            }
        }
        assertSame(index, Samples.index(List.copyOf(now.values())));
        assertSame(IndexUpdater.merge(index), index);
    }

    @Test
    void 旧的快照不会被后来的更新改掉() throws IOException {
        Snapshot before = Samples.index(Samples.drafts(500));
        long total = Samples.search(Samples.engine(before), "").total();
        Snapshot after = IndexUpdater.apply(before, List.of(), List.of(1L, 2L, 3L));
        assertThat(Samples.search(Samples.engine(before), "").total()).isEqualTo(total);
        assertThat(Samples.search(Samples.engine(after), "").total()).isEqualTo(total - 3);
    }

    @Test
    void 一边更新一边查_看到的总是完整的一份() throws Exception {
        // 每次更新都把同一件商品换个牌子，任何时候搜“腰带”都应该正好有 1 件
        Snapshot first = IndexUpdater.apply(Samples.index(Samples.drafts(800)), List.of(belt(0)), List.of());
        AtomicReference<SearchEngine> engine = new AtomicReference<>(Samples.engine(first));
        List<Long> wrong = Collections.synchronizedList(new ArrayList<>());
        Thread writer = new Thread(() -> {
            for (int i = 1; i <= 400; i++) {
                SearchEngine now = engine.get();
                engine.set(now.withIndex(IndexUpdater.apply(now.index(), List.of(belt(i)), List.of((long) i))));
            }
        });
        List<Thread> readers = new ArrayList<>();
        for (int t = 0; t < 4; t++) readers.add(new Thread(() -> {
            while (writer.isAlive()) {
                long total = Samples.search(engine.get(), "荧光腰带").total();
                if (total != 1) wrong.add(total);
            }
        }));
        writer.start();
        readers.forEach(Thread::start);
        writer.join();
        for (Thread r : readers) r.join();
        assertThat(wrong).isEmpty();
        assertThat(engine.get().index().live()).isEqualTo(401);
    }

    private static SearchDoc belt(int i) {
        return Samples.doc(9999, "帽子", "牌子" + i % 3, "荧光腰带", "黑色", "百搭", 1000 + i, i);
    }

    @Test
    void 写进文件再读回来一模一样(@TempDir Path dir) throws IOException {
        Snapshot index = Samples.index(Samples.drafts(2000));
        Path file = dir.resolve("sub/search.idx");
        IndexFile.save(index, file);
        Snapshot loaded = IndexFile.load(file);
        assertSame(loaded, index);
        assertThat(loaded.meta()).isEqualTo(index.meta());
        assertThat(loaded.terms()).isEqualTo(index.terms());
        assertThat(loaded.suggestions().items()).isEqualTo(index.suggestions().items());
        assertThat(Files.list(file.getParent())).containsExactly(file);
        // 读回来以后还能接着更新
        assertThat(IndexUpdater.apply(loaded, List.of(belt(1)), List.of(1L)).live()).isEqualTo(2000);
    }

    @Test
    void 文件不完整要报错_不能当成好的用(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("search.idx");
        IndexFile.save(Samples.index(Samples.drafts(200)), file);
        byte[] all = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(all, all.length - 100));
        assertThatThrownBy(() -> IndexFile.load(file)).isInstanceOf(IOException.class);
        Files.writeString(file, "不是索引");
        assertThatThrownBy(() -> IndexFile.load(file)).isInstanceOf(IOException.class);
    }
}
