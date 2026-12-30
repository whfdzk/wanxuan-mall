package com.wanxuan.shop.product;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Review {
    private Long id;
    private Long productId;
    private String nickname;
    private Integer score;
    private String content;
    private String specText;
    private LocalDateTime createdAt;
}
