package com.wanxuan.shop.common;

import lombok.Getter;

/** 业务上走不下去的情况，message 直接给用户看 */
@Getter
public class BizException extends RuntimeException {
    private final int code;

    public BizException(String message) {
        this(1, message);
    }

    public BizException(int code, String message) {
        // 最后一个 false：不收集调用栈。没抢到是正常结果，秒杀时一秒几千次，收集调用栈很费 CPU
        super(message, null, false, false);
        this.code = code;
    }
}
