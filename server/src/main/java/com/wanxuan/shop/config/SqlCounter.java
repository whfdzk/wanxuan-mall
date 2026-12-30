package com.wanxuan.shop.config;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/** 数一数一共发了多少条 SQL。比较“排队前后数据库压力降了多少”靠它，不靠感觉 */
@Component
@Intercepts({
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
public class SqlCounter implements Interceptor {
    private final AtomicLong reads = new AtomicLong();
    private final AtomicLong writes = new AtomicLong();

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        ("query".equals(invocation.getMethod().getName()) ? reads : writes).incrementAndGet();
        return invocation.proceed();
    }

    public long reads() {
        return reads.get();
    }

    public long writes() {
        return writes.get();
    }

    public void reset() {
        reads.set(0);
        writes.set(0);
    }
}
