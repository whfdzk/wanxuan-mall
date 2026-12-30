package com.wanxuan.shop.search.query;

/** 搜索时要向外面打听的两件事。做成接口，单元测试不用起数据库 */
public interface ShopView {
    /** 打完折的价。按价格筛选、排序都用它，和用户在列表上看到的一致 */
    int finalPrice(long productId, int categoryId, int price);

    String categoryName(int categoryId);
}
