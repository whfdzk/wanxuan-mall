package com.wanxuan.shop.auth;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.config.AppProps;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    /** 不登录也能用的接口 */
    private static final List<String> OPEN = List.of("/api/ping", "/api/auth/login", "/api/auth/register",
            "/api/home", "/api/search", "/api/products/", "/api/pay/callback", "/api/ai/status", "/api/ai/review-summary/");

    private final TokenStore tokens;
    private final AppProps props;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String path = pathOf(request);
        if (path.startsWith("/api/bench/")) {
            // 实测接口默认当它不存在
            if (!props.isBenchEnabled()) throw new BizException(404, "没有这个接口");
            return true;
        }

        Login.LoginUser user = tokens.find(tokenOf(request));
        if (OPEN.stream().noneMatch(path::startsWith)) {
            if (user == null) throw new BizException(401, "请先登录");
            if (path.startsWith("/api/admin/") && !"ADMIN".equals(user.role())) {
                throw new BizException(403, "这个功能只有管理员能用");
            }
        }
        // 都通过了才记下是谁。中途抛出去的话 afterCompletion 不会执行，这个人的身份会留在线程上，被下一个请求捡到
        if (user != null) Login.set(user);
        return true;
    }

    /**
     * 按“实际要执行哪个接口”来判断，不看网址原文。
     * 网址有很多种写法：/api/%61dmin/orders、/api/admin;x=1/orders 都会进到管理端的接口，拿原文比开头就漏过去了。
     */
    private static String pathOf(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return pattern == null ? request.getRequestURI() : pattern.toString();
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Login.clear();
    }

    static String tokenOf(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
    }
}
