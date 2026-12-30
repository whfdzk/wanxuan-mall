package com.wanxuan.shop.seckill;

import lombok.Data;

@Data
public class SeckillItem {
    private Long id;
    private Long eventId;
    private Long productId;
    private Long skuId;
    private Integer price;
    private Integer total;
    private Integer stock;
}
