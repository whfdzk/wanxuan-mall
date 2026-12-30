package com.wanxuan.shop.search;

import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.query.SearchEngine;
import com.wanxuan.shop.search.text.Synonyms;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("找、同义词、筛选、排序")
class SearchEngineTest {
    private SearchEngine engine;

    @BeforeEach
    void prepare() throws IOException {
        List<SearchDoc> docs = List.of(
                Samples.doc(1, "连衣裙", "南麓", "南麓 收腰显瘦连衣裙", "酒红,黑色", "收腰、显瘦", 19900, 100),
                Samples.doc(2, "连衣裙", "木白", "木白 法式复古裙子", "红色", "法式、复古", 9900, 5000),
                Samples.doc(3, "连衣裙", "南麓", "南麓 度假碎花裙", "蓝色", "度假、宽松", 29900, 10),
                Samples.doc(4, "帽子", "青岑", "青岑 红色防晒棒球帽", "红色", "防晒、百搭", 4900, 800),
                Samples.doc(5, "口红", "木白", "木白 哑光不沾杯口红", "红色", "哑光、不沾杯", 12900, 300),
                Samples.doc(6, "保温杯", "简野", "简野 便携弹盖保温杯", "白色", "便携、弹盖", 8900, 50),
                Samples.doc(7, "耳机", "简野", "简野 降噪长续航蓝牙耳机", "黑色", "降噪、长续航", 39900, 2000));
        engine = Samples.engine(Samples.index(docs));
    }

    private SearchResult search(String q) {
        return Samples.search(engine, q);
    }

    @Test
    void 颜色不在标题里也找得到_同义词也算() {
        SearchResult r = search("红色连衣裙");
        assertThat(r.ids()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(r.words()).containsExactly("红色", "连衣裙");
        assertThat(r.expanded()).contains(new Expanded("红色", List.of("酒红")));
        assertThat(r.relaxed()).isFalse();
    }

    @Test
    void 第二版只看标题() {
        SearchResult r = engine.search(2, SearchQuery.of("红色连衣裙", 10), Set.of());
        // 只有 1 号标题写了连衣裙，4 号标题写了红色，各命中一个词，卖得多的在前
        assertThat(r.ids()).containsExactly(4L, 1L);
        assertThat(r.facets()).isEqualTo(Facets.EMPTY);
    }

    @Test
    void 写得一模一样的排在同义词前面() {
        assertThat(search("碎花裙").ids()).startsWith(3L).containsExactlyInAnyOrder(1L, 2L, 3L);
    }

    @Test
    void 搜杯子找到保温杯_不会冒出不沾杯的口红() {
        assertThat(search("杯子").ids()).containsExactly(6L);
    }

    @Test
    void 单独一个颜色字也认得() {
        assertThat(search("想买一条红裙子").ids()).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void 全都命中的一件都没有才放宽_而且东西不能换() {
        SearchResult r = search("红色降噪耳机");
        assertThat(r.relaxed()).isTrue();
        // 丢掉“红色”，留下耳机；不会拿红帽子来凑
        assertThat(r.ids()).containsExactly(7L);
    }

    @Test
    void 店里没有的东西就老实说没有() {
        SearchResult r = search("红色冰箱");
        assertThat(r.total()).isZero();
        assertThat(r.relaxed()).isFalse();
    }

    @Test
    void 同义词改了马上生效_词典里没有的词也行() {
        assertThat(search("布拉吉").total()).isZero();
        SearchEngine changed = engine.withSynonyms(Synonyms.of(List.of(List.of("连衣裙", "布拉吉"))));
        assertThat(Samples.search(changed, "布拉吉").ids()).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(Samples.search(changed, "红色布拉吉").ids()).containsExactly(2L);
    }

    @Test
    void 每组的数字不受自己那组的条件影响() {
        SearchQuery q = new SearchQuery("连衣裙", null, List.of("南麓"), List.of("红色"), null, null, null, 1, 10);
        SearchResult r = engine.search(3, q, Set.of());
        assertThat(r.ids()).containsExactly(1L);
        // 品牌这组：红色连衣裙里两个牌子都有，不管现在选的是哪个
        assertThat(r.facets().brands()).containsExactlyInAnyOrder(new Facets.NameCount("南麓", 1), new Facets.NameCount("木白", 1));
        // 颜色这组：南麓的两条连衣裙一共三种颜色
        assertThat(r.facets().colors()).containsExactlyInAnyOrder(new Facets.NameCount("红色", 1),
                new Facets.NameCount("黑色", 1), new Facets.NameCount("蓝色", 1));
        // 价格这组：两个条件都要符合
        assertThat(r.facets().prices()).containsExactly(new Facets.PriceCount(10000, 20000, "100–200 元", 1));
    }

    @Test
    void 点了价格段以后的件数和数字一致() {
        for (Facets.PriceCount p : search("").facets().prices()) {
            SearchQuery q = new SearchQuery("", null, null, null, p.min(), p.max(), null, 1, 100);
            assertThat(engine.search(3, q, Set.of()).total()).isEqualTo(p.count());
        }
    }

    @Test
    void 排序和分页() {
        SearchQuery cheap = new SearchQuery("", null, null, null, null, null, "priceAsc", 1, 3);
        assertThat(engine.search(3, cheap, Set.of()).ids()).containsExactly(4L, 6L, 2L);
        SearchQuery next = new SearchQuery("", null, null, null, null, null, "priceAsc", 2, 3);
        assertThat(engine.search(3, next, Set.of()).ids()).containsExactly(5L, 1L, 3L);
        SearchQuery hot = new SearchQuery("", null, null, null, null, null, "sales", 1, 2);
        assertThat(engine.search(3, hot, Set.of()).ids()).containsExactly(2L, 7L);
        SearchQuery far = new SearchQuery("", null, null, null, null, null, null, 9, 3);
        assertThat(engine.search(3, far, Set.of()).ids()).isEmpty();
    }

    @Test
    void 联想词开头对上的在前() {
        List<SearchDoc> docs = Samples.drafts(3000);
        SearchEngine many = engine.withIndex(unchecked(docs));
        assertThat(many.index().suggestions().find("连")).startsWith("连衣裙").hasSizeLessThanOrEqualTo(8);
        assertThat(many.index().suggestions().find("酒红连")).containsExactly("酒红连衣裙");
        assertThat(many.index().suggestions().find("t")).contains("T恤");
        assertThat(many.index().suggestions().find("")).isEmpty();
    }

    private static Snapshot unchecked(List<SearchDoc> docs) {
        try {
            return Samples.index(docs);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
