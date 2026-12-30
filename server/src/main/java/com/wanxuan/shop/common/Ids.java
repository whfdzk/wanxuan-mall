package com.wanxuan.shop.common;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public final class Ids {
    private static final AtomicInteger SEQ = new AtomicInteger(ThreadLocalRandom.current().nextInt(10000));

    private Ids() {
    }

    /** 单号：前缀 + 时间 + 4 位流水 + 3 位随机数。订单号上有唯一索引，真撞了会报错，不会错乱 */
    public static String next(String prefix) {
        int seq = Math.floorMod(SEQ.incrementAndGet(), 10000);
        int random = ThreadLocalRandom.current().nextInt(1000);
        return prefix + Times.compact(Times.now()) + String.format("%04d%03d", seq, random);
    }
}
