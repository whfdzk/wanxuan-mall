package com.wanxuan.shop.search;

import java.util.List;

/** 搜的是 word，同时也找了写着 to 里这些词的商品 */
public record Expanded(String word, List<String> to) {
}
