package com.wanxuan.shop.seckill;

/** 抢购的结果，或者还在排队 */
public record SeckillResult(String state, String token, Long orderId, String message) {
    static SeckillResult done(String token, long orderId) {
        return new SeckillResult("DONE", token, orderId, "抢到了，请尽快付款");
    }

    static SeckillResult queuing(String token) {
        return new SeckillResult("QUEUING", token, null, "抢到名额了，正在生成订单");
    }

    static SeckillResult failed(String token, String message) {
        return new SeckillResult("FAILED", token, null, message);
    }
}
