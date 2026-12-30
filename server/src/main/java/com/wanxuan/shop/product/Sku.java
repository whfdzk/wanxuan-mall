package com.wanxuan.shop.product;

import lombok.Data;

/** 真正能买的那一种：酒红/M。价格和库存挂在它上面 */
@Data
public class Sku {
    private Long id;
    private Long productId;
    private String specText;
    private String color;
    private Integer price;
    private Integer stock;
    private Integer sold;
    private String status;
}
