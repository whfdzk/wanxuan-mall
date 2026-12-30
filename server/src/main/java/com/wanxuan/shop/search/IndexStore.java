package com.wanxuan.shop.search;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Category;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.search.index.IndexBuilder;
import com.wanxuan.shop.search.index.IndexFile;
import com.wanxuan.shop.search.index.IndexUpdater;
import com.wanxuan.shop.search.index.Meta;
import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.ShopDictionary;
import com.wanxuan.shop.search.text.Synonyms;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 索引从哪来：读文件，或者照数据库重建。只管造出来，什么时候换上去由 SearchService 决定 */
@Slf4j
@Component
@RequiredArgsConstructor
class IndexStore {
    /** 改过的商品超过十分之一，一件件补还不如重建 */
    private static final int REBUILD_RATIO = 10;

    private final ProductDocs docs;
    private final Categories categories;
    private final SynonymMapper synonyms;
    private final AppProps props;

    Snapshot loadOrBuild() {
        Meta.Stamp now = docs.stamp();
        Snapshot saved = read();
        if (saved == null) return build();
        if (now.equals(saved.meta().stamp())) {
            log.info("搜索索引从文件读出，{} 件商品", saved.live());
            return saved;
        }
        return catchUp(saved, now);
    }

    /** 文件比数据库旧：差得少就只补改过的，差得多就重建 */
    private Snapshot catchUp(Snapshot saved, Meta.Stamp now) {
        Meta.Stamp old = saved.meta().stamp();
        long changedRows = docs.countSince(old.lastUpdate());
        // 旧的行数加上新来的，不等于现在的行数，说明有商品被直接删了，补不出来
        boolean someDeleted = old.rows() + docs.countAfterId(old.maxId()) != now.rows();
        if (someDeleted || changedRows * REBUILD_RATIO > now.rows()) return build();

        List<Product> changed = docs.changedSince(old.lastUpdate());
        List<SearchDoc> onSale = changed.stream().filter(ProductDocs::onSale).map(docs::toDoc).toList();
        List<Long> gone = changed.stream().filter(p -> !ProductDocs.onSale(p)).map(Product::getId).toList();
        Snapshot merged = IndexUpdater.merge(IndexUpdater.apply(saved, onSale, gone));
        Snapshot next = merged.withMeta(new Meta(now, saved.meta().buildMs(), saved.meta().builtAt()));
        write(next);
        log.info("搜索索引从文件读出，又补上改过的 {} 件", changed.size());
        return next;
    }

    Snapshot build() {
        // 先记下商品表的样子再读商品。读的过程中有人改了商品，下次启动比对时会发现，再补一遍，不会漏
        Meta.Stamp stamp = docs.stamp();
        List<String> names = categories.all().values().stream().filter(c -> c.getParentId() != 0).map(Category::getName).toList();
        Dictionary dictionary = ShopDictionary.build(names, docs.brands(), synonymGroups());
        IndexBuilder builder = new IndexBuilder(dictionary);
        docs.eachOnSale(builder::add);
        Snapshot built = builder.build(stamp);
        write(built);
        log.info("搜索索引建好：{} 件商品，{} 个词，{} 毫秒", built.live(), built.terms(), built.meta().buildMs());
        return built;
    }

    Synonyms synonyms() {
        return Synonyms.of(synonymGroups());
    }

    private List<List<String>> synonymGroups() {
        return synonyms.selectList(Wrappers.<Synonym>lambdaQuery().orderByAsc(Synonym::getId)).stream()
                .map(s -> Csv.split(s.getWords())).toList();
    }

    long fileSize() {
        try {
            return Files.exists(file()) ? Files.size(file()) : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    private Path file() {
        return props.searchFile();
    }

    private Snapshot read() {
        if (!Files.exists(file())) return null;
        try {
            return IndexFile.load(file());
        } catch (IOException | RuntimeException e) {
            // 文件坏了不要紧，数据都在数据库里，重建一份就是
            log.warn("索引文件读不出来，重建：{}", e.getMessage());
            return null;
        }
    }

    private void write(Snapshot snapshot) {
        try {
            IndexFile.save(snapshot, file());
        } catch (IOException e) {
            log.warn("索引没能存成文件，不影响搜索，下次启动会重建：{}", e.getMessage());
        }
    }
}
