package com.wanxuan.shop.price;

import java.util.Set;

/** 一种优惠管哪些商品。categoryIds 里已经包含了下级类目 */
public record Scope(boolean all, Set<Long> categoryIds, Set<Long> productIds) {
    public static final Scope ALL = new Scope(true, Set.of(), Set.of());

    public boolean covers(long productId, long categoryId) {
        return all || categoryIds.contains(categoryId) || productIds.contains(productId);
    }

    /** 管得越窄越先算：单品活动先于类目活动，类目先于全场 */
    int width() {
        return all ? 2 : productIds.isEmpty() ? 1 : 0;
    }
}
