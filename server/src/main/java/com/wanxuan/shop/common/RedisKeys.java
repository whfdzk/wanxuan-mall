package com.wanxuan.shop.common;

import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 用到的 Redis 键都在这里，想知道 Redis 里存了什么，看这一个文件就够 */
@Component
@RequiredArgsConstructor
public class RedisKeys {
    private final AppProps props;

    private String key(Object... parts) {
        StringBuilder sb = new StringBuilder(props.getRedisPrefix());
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    /** 登录凭证 → 用户 id 和角色 */
    public String token(String token) { return key("token", token); }

    /** 到点要关的订单：有序集合，分数是到期时间 */
    public String orderDelay() { return key("order", "delay"); }

    /** 秒杀商品还剩几件（预扣用的，真正说了算的是数据库） */
    public String seckillStock(long itemId) { return key("seckill", "stock", itemId); }

    /** 抢过这件的人 */
    public String seckillUsers(long itemId) { return key("seckill", "users", itemId); }

    /** 抢到了、但订单还没写进数据库的有几个 */
    public String seckillPending(long itemId) { return key("seckill", "pending", itemId); }

    /** 等着下单的队伍 */
    public String seckillStream() { return key("seckill", "stream"); }

    /** 某次抢购的结果 */
    public String seckillResult(String token) { return key("seckill", "result", token); }
}
