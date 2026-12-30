package com.wanxuan.shop.search;

import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.search.bench.DraftDocs;
import com.wanxuan.shop.search.index.IndexBuilder;
import com.wanxuan.shop.search.index.Meta;
import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.query.SearchEngine;
import com.wanxuan.shop.search.query.ShopView;
import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.ShopDictionary;
import com.wanxuan.shop.search.text.Synonyms;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 测试共用的材料，全在内存里，不连数据库 */
public final class Samples {
    static final ShopView SHOP = new ShopView() {
        @Override
        public int finalPrice(long productId, int categoryId, int price) {
            return price;
        }

        @Override
        public String categoryName(int categoryId) {
            return Catalog.leaf(categoryId).name();
        }
    };

    private Samples() {
    }

    static SearchDoc doc(long id, String category, String brand, String title, String colors, String features, int price, int sales) {
        Catalog.Leaf leaf = Catalog.leaves().stream().filter(l -> l.name().equals(category)).findFirst().orElseThrow();
        return new SearchDoc(id, (int) leaf.id(), category, leaf.top(), brand, title, Csv.split(colors),
                Map.of("材质", leaf.materials().get(0), "特点", features), price, sales);
    }

    /** 照着 02-data.sql 里的同义词来，和真跑的时候一样 */
    static List<List<String>> synonymGroups() throws IOException {
        String sql = Files.readString(Path.of("../sql/02-data.sql"), StandardCharsets.UTF_8);
        String part = sql.substring(sql.indexOf("INSERT INTO synonym"));
        Matcher m = Pattern.compile("\\('([^']+)'\\)").matcher(part.substring(0, part.indexOf(';')));
        List<List<String>> groups = new ArrayList<>();
        while (m.find()) groups.add(Csv.split(m.group(1)));
        return groups;
    }

    static Dictionary dictionary() throws IOException {
        return ShopDictionary.build(Catalog.leaves().stream().map(Catalog.Leaf::name).toList(),
                List.of("南麓", "木白", "青岑", "简野"), synonymGroups());
    }

    static Snapshot index(List<SearchDoc> docs) throws IOException {
        IndexBuilder builder = new IndexBuilder(dictionary());
        docs.forEach(builder::add);
        return builder.build(new Meta.Stamp(docs.size(), LocalDateTime.of(2026, 1, 5, 8, 30), docs.size()));
    }

    static List<SearchDoc> drafts(int count) {
        List<SearchDoc> docs = new ArrayList<>();
        for (long no = 1; no <= count; no++) docs.add(DraftDocs.make(no));
        return docs;
    }

    static SearchEngine engine(Snapshot index) throws IOException {
        return new SearchEngine(index, Synonyms.of(synonymGroups()), SHOP);
    }

    static SearchResult search(SearchEngine engine, String q) {
        return engine.search(3, SearchQuery.of(q, 1000), Set.of());
    }
}
