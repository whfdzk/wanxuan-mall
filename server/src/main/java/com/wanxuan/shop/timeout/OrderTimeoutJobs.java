package com.wanxuan.shop.timeout;

import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.order.Order;
import com.wanxuan.shop.order.OrderCloser;
import com.wanxuan.shop.order.OrderMapper;
import com.wanxuan.shop.order.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 【亮点 订单和超时关单】三版看 app.order.version。
 * 第一版：隔一段时间把订单表整个扫一遍。第二版：下单时发延迟消息，到点来关。
 * 第三版：到点带着状态去关，付了就不动；再加一遍慢扫，兜住丢掉的消息。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutJobs {
    private static final String REASON = "超时没有付款";
    private final AppProps props;
    private final OrderMapper orders;
    private final OrderDelayQueue queue;
    private final OrderCloser closer;
    private long lastScan = 0;

    /** 第一版。每秒醒一次，够了间隔才扫，这样改配置不用重启 */
    @Scheduled(fixedDelay = 1000)
    public void scanWholeTable() {
        if (props.getOrder().getVersion() != 1) return;
        if (System.currentTimeMillis() - lastScan < props.getScanSeconds() * 1000L) return;
        lastScan = System.currentTimeMillis();
        LocalDateTime now = Times.now();
        List<Long> expired = orders.scanAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.UNPAID && o.getExpireAt().isBefore(now)).map(Order::getId).toList();
        expired.forEach(id -> quietly(id, () -> closer.closeAnyway(id, REASON)));
    }

    /** 第二、三版。每 0.2 秒看一眼有没有到点的 */
    @Scheduled(fixedDelay = 200)
    public void consumeDelay() {
        int version = props.getOrder().getVersion();
        if (version == 1) return;
        List<Long> ids = queue.due(200);
        if (ids.isEmpty()) return;
        if (version == 2) consumeV2(ids);
        else consumeV3(ids);
    }

    /** 先把消息拿走再处理，处理到一半程序挂了，这些订单就再也没人来关 */
    private void consumeV2(List<Long> ids) {
        ids.forEach(queue::remove);
        List<Long> unpaid = orders.selectByIds(ids).stream()
                .filter(o -> o.getStatus() == OrderStatus.UNPAID).map(Order::getId).toList();
        unpaid.forEach(id -> quietly(id, () -> closer.closeAnyway(id, REASON)));
    }

    /** 处理完再拿走消息。中途挂了，重启后会再收到一次；收两次也没关系，第二次影响 0 行 */
    private void consumeV3(List<Long> ids) {
        for (Long id : ids) {
            if (quietly(id, () -> closer.closeIfUnpaid(id, REASON))) queue.remove(id);
        }
    }

    /** 第三版的兜底：一分钟一次，只找过期 5 秒以上还没关的，正常情况下一条都没有 */
    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void slowScan() {
        if (props.getOrder().getVersion() < 3) return;
        List<Long> missed = orders.findExpired(Times.now().minusSeconds(5));
        if (!missed.isEmpty()) log.info("慢扫补关了 {} 个漏掉的订单", missed.size());
        missed.forEach(id -> quietly(id, () -> closer.closeIfUnpaid(id, REASON)));
    }

    private boolean quietly(long id, Runnable task) {
        try {
            task.run();
            return true;
        } catch (Exception e) {
            log.warn("关闭超时订单 {} 失败，下次再试", id, e);
            return false;
        }
    }
}
