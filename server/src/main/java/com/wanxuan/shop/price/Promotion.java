package com.wanxuan.shop.price;

import lombok.Data;

import java.time.LocalDateTime;

/** 自动生效的活动：单品打折或满减 */
@Data
public class Promotion {
    private Long id;
    private String name;
    private String type;
    private String scopeType;
    private String scopeIds;
    private String rule;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String status;
}
