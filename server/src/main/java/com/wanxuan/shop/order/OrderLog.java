package com.wanxuan.shop.order;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OrderLog {
    private Long id;
    private Long orderId;
    private String fromStatus;
    private String toStatus;
    private String note;
    private LocalDateTime createdAt;
}
