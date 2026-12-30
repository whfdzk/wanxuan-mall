package com.wanxuan.shop.seckill;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SeckillEvent {
    private Long id;
    private String name;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Boolean settled;

    public String state(LocalDateTime now) {
        if (now.isBefore(startAt)) return "COMING";
        return now.isBefore(endAt) ? "RUNNING" : "ENDED";
    }
}
