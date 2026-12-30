package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.boot.ProductFactory;
import com.wanxuan.shop.search.index.SearchDoc;

/** 用造演示商品的那套办法，直接在内存里造，不进数据库 */
public final class DraftDocs {
    private DraftDocs() {
    }

    public static SearchDoc make(long no) {
        ProductFactory.Draft d = ProductFactory.make(no);
        Catalog.Leaf leaf = d.leaf();
        return new SearchDoc(no, (int) leaf.id(), leaf.name(), leaf.top(), d.brand(), d.title(), d.colors(), d.attrs(),
                d.minPrice(), d.sales());
    }
}
