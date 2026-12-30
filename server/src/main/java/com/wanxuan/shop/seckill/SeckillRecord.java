package com.wanxuan.shop.seckill;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SeckillRecord {
    private Long id;
    private Long itemId;
    private Long userId;
    private Long orderId;
    private LocalDateTime createdAt;
}
