package com.wanxuan.shop.pay;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Payment {
    private Long id;
    private String payNo;
    private Long orderId;
    private Long userId;
    private String subject;
    private Integer amount;
    private Integer refunded;
    private String status;
    private String channelNo;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
