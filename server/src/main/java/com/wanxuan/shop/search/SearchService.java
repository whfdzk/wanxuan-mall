package com.wanxuan.shop.search;

import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.search.index.IndexUpdater;
import com.wanxuan.shop.search.index.Meta;
import com.wanxuan.shop.search.index.SearchDoc;
import com.wanxuan.shop.search.index.Snapshot;
import com.wanxuan.shop.search.query.SearchEngine;
import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.Synonyms;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 商品搜索的入口，别的模块只用这一个类。
 * <p>
 * 查询不加锁：开头读一次 engine，之后一直用这一份，中途别人换了新的也不影响。
 * 更新要排队（synchronized）：两个人同时在旧索引上各改各的，后换上去的会把先换的那次改动弄丢。
 */
@Service
@RequiredArgsConstructor
public class SearchService {
    private final AppProps props;
    private final Categories categories;
    private final IndexStore store;
    private final ProductDocs docs;
    private final LikeSearch likeSearch;
    private final LiveShopView shop;
    /** volatile：换上新的以后，别的线程要马上看到 */
    private volatile SearchEngine engine;

    public SearchResult search(SearchQuery q) {
        return search(props.getSearch().getVersion(), q);
    }

    /** 实测时三版要轮着跑，所以版本能单独指定 */
    public SearchResult search(int version, SearchQuery q) {
        Set<Long> scope = q.categoryId() == null ? Set.of() : categories.withChildren(q.categoryId());
        return version == 1 ? likeSearch.search(q, scope) : engine().search(version, q, scope);
    }

    public List<String> suggest(String q) {
        return engine().index().suggestions().find(q);
    }

    /** 启动时调用：有索引文件就读，没有就建 */
    public synchronized void loadOrBuild() {
        engine = new SearchEngine(store.loadOrBuild(), store.synonyms(), shop);
    }

    public synchronized void rebuild() {
        engine = new SearchEngine(store.build(), store.synonyms(), shop);
    }

    public synchronized void reloadSynonyms() {
        engine = engine().withSynonyms(store.synonyms());
    }

    /**
     * 商品上架、下架、改标题改价以后调用，要等事务提交。
     * 只收编号，进了锁再去数据库读：两个人先后改同一件商品，后进来的读到的一定是最新的，不会用旧标题盖掉新标题。
     */
    public synchronized void onProductChanged(long productId) {
        Product p = docs.one(productId);
        Snapshot now = engine().index();
        Snapshot next = ProductDocs.onSale(p) ? IndexUpdater.apply(now, List.of(docs.toDoc(p)), List.of())
                : IndexUpdater.apply(now, List.of(), List.of(productId));
        engine = engine.withIndex(next);
    }

    // 下面三个给实测用

    public List<SearchDoc> allDocs() {
        List<SearchDoc> all = new ArrayList<>();
        docs.eachOnSale(all::add);
        return all;
    }

    public Dictionary dictionary() {
        return engine().index().dictionary();
    }

    public Synonyms synonyms() {
        return store.synonyms();
    }

    /** 管理端看的索引信息 */
    public record IndexInfo(int docs, int terms, long buildMs, long fileSize, LocalDateTime builtAt) {
    }

    public IndexInfo indexInfo() {
        Snapshot s = engine().index();
        Meta meta = s.meta();
        return new IndexInfo(s.live(), s.terms(), meta.buildMs(), store.fileSize(), meta.builtAt());
    }

    /** 正常情况启动时就建好了。万一有人来得太早，在这里等它建完 */
    private SearchEngine engine() {
        if (engine == null) {
            synchronized (this) {
                if (engine == null) loadOrBuild();
            }
        }
        return engine;
    }
}
