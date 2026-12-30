package com.wanxuan.shop.admin;

import lombok.Data;

/** 商品检索结果行，多表拼出来的那几列 */
@Data
public class ProductHit {
    private Long id;
    private String title;
    private String brand;
    private Long categoryId;
    /** 最低价，分 */
    private Integer minPrice;
    private Integer sales;
    private String status;
    private Integer skuCount;
    private Integer stock;
}
