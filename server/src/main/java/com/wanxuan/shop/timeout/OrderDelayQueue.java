package com.wanxuan.shop.timeout;

import com.wanxuan.shop.common.RedisKeys;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.order.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/**
 * 延迟消息。Redis 没有现成的延迟队列，用有序集合代替：分数是到期的毫秒数，
 * 每隔一小会儿把分数小于现在的取出来，就是到点的订单。
 */
@Component
@RequiredArgsConstructor
public class OrderDelayQueue {
    private final StringRedisTemplate redis;
    private final RedisKeys keys;
    private final AppProps props;

    /** 下单提交以后调。还在用扫表的第一版不需要发 */
    public void add(Order order) {
        if (props.getOrder().getVersion() == 1) return;
        long at = order.getExpireAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        redis.opsForZSet().add(keys.orderDelay(), String.valueOf(order.getId()), at);
    }

    List<Long> due(int limit) {
        Set<String> ids = redis.opsForZSet().rangeByScore(keys.orderDelay(), 0, System.currentTimeMillis(), 0, limit);
        return ids == null ? List.of() : ids.stream().map(Long::parseLong).toList();
    }

    void remove(long orderId) {
        redis.opsForZSet().remove(keys.orderDelay(), String.valueOf(orderId));
    }
}
