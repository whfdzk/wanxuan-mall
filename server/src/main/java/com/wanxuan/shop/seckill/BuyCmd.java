package com.wanxuan.shop.seckill;

/** 一次抢购 */
public record BuyCmd(long itemId, long userId, String requestId, long addressId) {
    /** 凭证里带着用户编号，别人拿到也查不了 */
    String token() {
        return userId + "-" + itemId + "-" + requestId;
    }
}
