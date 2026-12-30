package com.wanxuan.shop.auth;

import com.wanxuan.shop.common.BizException;

/** 当前是谁在访问。拦截器放进来，请求结束时清掉（线程会被下一个请求复用） */
public final class Login {
    private static final ThreadLocal<LoginUser> CURRENT = new ThreadLocal<>();

    public record LoginUser(long id, String role) {
    }

    private Login() {
    }

    static void set(LoginUser user) { CURRENT.set(user); }

    static void clear() { CURRENT.remove(); }

    /** 没登录返回 null，给“登不登录都能看”的页面用 */
    public static Long userIdOrNull() {
        LoginUser user = CURRENT.get();
        return user == null ? null : user.id();
    }

    public static long userId() {
        LoginUser user = CURRENT.get();
        if (user == null) throw new BizException(401, "请先登录");
        return user.id();
    }
}
