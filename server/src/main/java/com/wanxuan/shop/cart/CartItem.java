package com.wanxuan.shop.cart;

import lombok.Data;

@Data
public class CartItem {
    private Long id;
    private Long userId;
    private Long skuId;
    private Integer quantity;
    private Boolean checked;
}
