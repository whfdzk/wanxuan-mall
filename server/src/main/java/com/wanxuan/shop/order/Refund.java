package com.wanxuan.shop.order;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Refund {
    private Long id;
    private String refundNo;
    private Long orderId;
    private Integer amount;
    private String detail;
    private String operator;
    private LocalDateTime createdAt;
}
