package com.wanxuan.shop.product;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 一件商品，不管有几种颜色几个码都只有一行 */
@Data
public class Product {
    private Long id;
    private Long categoryId;
    private String brand;
    private String title;
    private String subtitle;
    /** 逗号隔开的颜色 */
    private String colors;
    /** 属性 JSON */
    private String attrs;
    /** 有哪几种规格，逗号隔开 */
    private String specNames;
    private Integer minPrice;
    private Integer sales;
    private BigDecimal score;
    private Integer reviewCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
