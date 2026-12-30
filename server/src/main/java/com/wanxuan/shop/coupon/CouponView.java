package com.wanxuan.shop.coupon;

import java.time.LocalDateTime;

public record CouponView(long id, Long userCouponId, String name, String text, String scopeText, int total, int claimed,
                         boolean canClaim, int claimedByMe, LocalDateTime startAt, LocalDateTime endAt, String status) {
}
