package com.wanxuan.shop.ai;

import lombok.Data;

/** 从一句话里认出来的需求，没提到的就是 null */
@Data
public class GuideIntent {
    /** 去掉价格、数量这些以后，拿去搜索的词 */
    private String keyword;
    private String category;
    private String color;
    /** 单位：分 */
    private Integer priceMin;
    private Integer priceMax;
    /** sales 卖得好 / priceAsc 便宜的 */
    private String sort;
    /** 什么场合用，如 露营、通勤 */
    private String scene;
}
