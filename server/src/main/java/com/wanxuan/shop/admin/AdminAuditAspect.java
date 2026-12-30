package com.wanxuan.shop.admin;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 管理端接口的审计切面。
 * 业务代码里一行日志都不用写，这里统一切进去：调的是哪个接口、带了什么参数、花了多久、成没成。
 * 走的是 Spring AOP 的环绕通知，异常会照原样抛回去，不影响接口本身的返回。
 */
@Slf4j
@Aspect
@Component
public class AdminAuditAspect {

    /** 只拦管理端 controller，用户端和定时任务不进日志 */
    @Pointcut("execution(* com.wanxuan.shop.admin.*Controller.*(..))")
    public void adminApi() {
    }

    @Around("adminApi()")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        String api = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        String args = args(joinPoint.getArgs());
        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            log.info("[操作审计] {} 参数={} 耗时={}ms 结果=成功", api, args, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable e) {
            log.warn("[操作审计] {} 参数={} 耗时={}ms 结果=失败：{}", api, args,
                    System.currentTimeMillis() - start, e.getMessage());
            throw e;
        }
    }

    /** 参数只留前 120 个字；请求、响应、上传文件这类对象打印出来没有意义，换成人能看懂的摘要 */
    private static String args(Object[] values) {
        if (values == null || values.length == 0) return "无";
        StringBuilder sb = new StringBuilder();
        for (Object v : values) {
            if (sb.length() > 0) sb.append(", ");
            String text;
            if (v instanceof MultipartFile file) {
                text = "文件(" + file.getOriginalFilename() + ", " + file.getSize() + "B)";
            } else if (v instanceof ServletRequest || v instanceof ServletResponse) {
                text = v.getClass().getSimpleName();
            } else {
                text = String.valueOf(v);
            }
            sb.append(text.length() > 120 ? text.substring(0, 120) + "..." : text);
        }
        return sb.toString();
    }
}