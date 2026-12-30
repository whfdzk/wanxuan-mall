package com.wanxuan.shop.product;

import java.math.BigDecimal;
import java.util.List;

/** 列表里的一格。skuId 和 specText 只有规格模块切到第一版时才有值 */
public record ProductCard(long id, Long skuId, String title, String brand, String art, String color, int price,
                          Integer originPrice, int sales, BigDecimal score, List<String> tags, String specText) {
}
