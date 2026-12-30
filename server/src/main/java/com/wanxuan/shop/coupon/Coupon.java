package com.wanxuan.shop.coupon;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Coupon {
    private Long id;
    private String name;
    private String type;
    private Integer threshold;
    private Integer cut;
    private Integer rate;
    private Integer maxCut;
    private String scopeType;
    private String scopeIds;
    private Integer total;
    private Integer claimed;
    private Integer perUser;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String status;

    /** 已经有人领走的券，到期时间只能往后延。往前提的话，手里的券会突然用不了 */
    public boolean canEndAt(LocalDateTime newEnd) {
        return claimed == 0 || !newEnd.isBefore(endAt);
    }
}
