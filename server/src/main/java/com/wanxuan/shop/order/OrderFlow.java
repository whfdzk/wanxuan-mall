package com.wanxuan.shop.order;

import com.wanxuan.shop.common.Times;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 改订单状态的唯一入口：路对不对、是不是已经被别人改了、记一笔日志，都在这里。要在事务里调 */
@Component
@RequiredArgsConstructor
public class OrderFlow {
    private final OrderMapper orders;
    private final OrderLogMapper logs;

    /** 返回 false 说明现在已经不是 from 这个状态了，别人抢先一步 */
    public boolean move(long orderId, OrderStatus from, OrderStatus to, String note) {
        if (!from.canGo(to)) throw new IllegalStateException("订单不能从“" + from.text + "”变成“" + to.text + "”");
        if (orders.move(orderId, from, to, note, Times.now()) == 0) return false;
        log(orderId, from.name(), to.name(), note);
        return true;
    }

    public void log(long orderId, String from, String to, String note) {
        OrderLog log = new OrderLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setNote(note == null ? "" : note);
        log.setCreatedAt(Times.now());
        logs.insert(log);
    }
}
