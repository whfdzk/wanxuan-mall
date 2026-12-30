package com.wanxuan.shop.product;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StockLog {
    private Long id;
    private Long skuId;
    private Integer delta;
    private String reason;
    private String refNo;
    private LocalDateTime createdAt;
}
