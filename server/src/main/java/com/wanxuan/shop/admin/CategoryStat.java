package com.wanxuan.shop.admin;

import lombok.Data;

/** 类目维度的汇总行 */
@Data
public class CategoryStat {
    private Long categoryId;
    private Long productCount;
    private Long sales;
    private Integer minPrice;
}
