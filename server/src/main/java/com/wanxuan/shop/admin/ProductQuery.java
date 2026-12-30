package com.wanxuan.shop.admin;

import java.util.List;

/**
 * 商品检索条件。字段全是可空的，页面填几个就按几个过滤，SQL 由 XML 里的 if 决定拼不拼。
 */
public record ProductQuery(String keyword, String brand, List<Long> categoryIds, String status,
                           Integer minPrice, Integer maxPrice, String sortBy) {
}
