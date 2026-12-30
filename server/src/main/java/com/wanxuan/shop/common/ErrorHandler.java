package com.wanxuan.shop.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {
    @ExceptionHandler(BizException.class)
    public R<Void> biz(BizException e) {
        return R.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> invalid(MethodArgumentNotValidException e) {
        var field = e.getBindingResult().getFieldError();
        return R.fail(400, field == null ? "参数不对" : field.getDefaultMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public R<Void> badRequest(Exception e) {
        return R.fail(400, "参数格式不对，请检查后再试");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public R<Void> notFound(NoResourceFoundException e) {
        return R.fail(404, "没有这个接口：" + e.getResourcePath());
    }

    /** 等锁等太久，或者两边互相等着、数据库挑了一个让它失败。什么都没改成，再试一次就好 */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public R<Void> busy(PessimisticLockingFailureException e) {
        log.warn("没拿到数据库的锁：{}", e.getMessage());
        return R.fail(500, "现在人太多了，请再试一次");
    }

    @ExceptionHandler(Exception.class)
    public R<Void> other(Exception e) {
        // 详细原因留在日志里，不给用户看，免得把表结构之类的泄露出去
        log.error("接口出错", e);
        return R.fail(500, "服务器开小差了，请稍后再试");
    }
}
