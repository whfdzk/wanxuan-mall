package com.wanxuan.shop.search.index;

import java.util.List;
import java.util.Map;

/** 建索引要用到的一件商品。和数据库的 Product 分开，索引这一块就不依赖数据库，测试时随手能造 */
public record SearchDoc(long id, int categoryId, String category, String topCategory, String brand, String title,
                        List<String> colors, Map<String, String> attrs, int price, int sales) {
}
