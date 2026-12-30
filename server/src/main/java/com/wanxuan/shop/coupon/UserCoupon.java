package com.wanxuan.shop.coupon;

import lombok.Data;

@Data
public class UserCoupon {
    private Long id;
    private Long couponId;
    private Long userId;
    private Integer seq;
    private String status;
    private Long orderId;
}
