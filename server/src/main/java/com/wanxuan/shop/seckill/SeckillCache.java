package com.wanxuan.shop.seckill;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 秒杀第三版在 Redis 里的那一半：剩几件、谁抢过、还有几单没写进数据库 */
@Component
@RequiredArgsConstructor
public class SeckillCache {
    static final String GROUP = "order";
    private static final Duration KEEP = Duration.ofDays(2);
    private static final int RESULT_KEEP_SECONDS = 30 * 60;

    /**
     * 抢一件。Redis 一次只执行一段脚本，执行时不会有别人插进来，所以下面几步等于一步：
     * 看库存 → 看抢没抢过 → 减一 → 记下这个人 → 排进下单队伍 → 记下“这个凭证在排队”。
     * 返回 1 抢到了；0 抢完了；-1 抢过了；-2 库存还没放进 Redis。
     */
    private static final DefaultRedisScript<Long> GRAB = new DefaultRedisScript<>("""
            local stock = redis.call('GET', KEYS[1])
            if not stock then return -2 end
            if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return -1 end
            if tonumber(stock) <= 0 then return 0 end
            redis.call('DECR', KEYS[1])
            redis.call('SADD', KEYS[2], ARGV[1])
            redis.call('INCR', KEYS[3])
            redis.call('XADD', KEYS[4], '*', 'itemId', ARGV[2], 'userId', ARGV[1], 'requestId', ARGV[3], 'addressId', ARGV[4])
            redis.call('HSET', KEYS[5], 'state', 'QUEUING', 'message', ARGV[5], 'orderId', '')
            redis.call('EXPIRE', KEYS[5], ARGV[6])
            return 1
            """, Long.class);

    /**
     * 一单处理完了：确认消息、记下结果，没写成功的把名额退回去。
     * 这几步必须在一段脚本里。分开做的话，退完名额、还没确认时程序挂了，重启后同一条消息又来一遍，名额就退了两次。
     * XACK 返回 0 说明这条消息已经确认过，后面的加减都做过了，不能再做。
     */
    private static final DefaultRedisScript<Long> FINISH = new DefaultRedisScript<>("""
            if redis.call('XACK', KEYS[4], ARGV[1], ARGV[2]) == 0 then return 0 end
            redis.call('XDEL', KEYS[4], ARGV[2])
            redis.call('HSET', KEYS[5], 'state', ARGV[4], 'message', ARGV[5], 'orderId', ARGV[6])
            redis.call('EXPIRE', KEYS[5], ARGV[7])
            if tonumber(redis.call('GET', KEYS[3]) or '0') > 0 then redis.call('DECR', KEYS[3]) end
            if ARGV[4] == 'FAILED' then
              redis.call('SREM', KEYS[2], ARGV[3])
              if redis.call('EXISTS', KEYS[1]) == 1 then redis.call('INCR', KEYS[1]) end
            end
            return 1
            """, Long.class);

    /** 关单后把这一件和这个人的资格还回去。Redis 里没有这场的数据就不用管，下次放进来时会照数据库的数放 */
    private static final DefaultRedisScript<Long> GIVE_BACK = new DefaultRedisScript<>("""
            redis.call('SREM', KEYS[2], ARGV[1])
            if redis.call('EXISTS', KEYS[1]) == 1 then redis.call('INCR', KEYS[1]) end
            return 1
            """, Long.class);

    /** 对账补差额：还有单子在路上、或者库存刚刚变过，就先不补，下一轮再看。第 3 个参数起是要从名单里去掉的人 */
    private static final DefaultRedisScript<Long> FIX = new DefaultRedisScript<>("""
            if tonumber(redis.call('GET', KEYS[2]) or '0') > 0 then return 0 end
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            redis.call('INCRBY', KEYS[1], ARGV[2] - ARGV[1])
            for i = 3, #ARGV do redis.call('SREM', KEYS[3], ARGV[i]) end
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final RedisKeys keys;
    private final SeckillItemMapper items;
    private final SeckillRecordMapper records;

    long grab(BuyCmd cmd) {
        List<String> k = List.of(keys.seckillStock(cmd.itemId()), keys.seckillUsers(cmd.itemId()),
                keys.seckillPending(cmd.itemId()), keys.seckillStream(), keys.seckillResult(cmd.token()));
        Long r = redis.execute(GRAB, k, String.valueOf(cmd.userId()), String.valueOf(cmd.itemId()), cmd.requestId(), String.valueOf(cmd.addressId()),
                SeckillResult.queuing(cmd.token()).message(), String.valueOf(RESULT_KEEP_SECONDS));
        return r == null ? 0 : r;
    }

    /** @param messageId 队伍里那条消息的编号，靠它保证同一条只算一次 */
    void finish(BuyCmd cmd, String messageId, SeckillResult r) {
        List<String> k = List.of(keys.seckillStock(cmd.itemId()), keys.seckillUsers(cmd.itemId()), keys.seckillPending(cmd.itemId()),
                keys.seckillStream(), keys.seckillResult(cmd.token()));
        redis.execute(FINISH, k, GROUP, messageId, String.valueOf(cmd.userId()), r.state(), r.message(),
                r.orderId() == null ? "" : String.valueOf(r.orderId()), String.valueOf(RESULT_KEEP_SECONDS));
    }

    /** 开抢前把库存放进去。已经有了就不动，正在抢的时候重复放会把数冲掉 */
    public void warm(long itemId) {
        String key = keys.seckillStock(itemId);
        if (redis.hasKey(key)) return;
        // 抢到了、单子还没写进数据库的那几件，数据库里还没减，要先刨掉
        int onTheWay = pending(itemId);
        // 名单要先放好，库存最后放：库存一出现，别人就能抢了
        List<Long> bought = records.usersOf(itemId);
        if (!bought.isEmpty()) {
            redis.opsForSet().add(keys.seckillUsers(itemId), bought.stream().map(String::valueOf).toArray(String[]::new));
            redis.expire(keys.seckillUsers(itemId), KEEP);
        }
        SeckillItem item = items.selectById(itemId);
        if (item == null) throw new BizException("没有这个秒杀商品");
        redis.opsForValue().setIfAbsent(key, String.valueOf(Math.max(0, item.getStock() - onTheWay)), KEEP);
    }

    public void forget(long itemId) {
        redis.delete(List.of(keys.seckillStock(itemId), keys.seckillUsers(itemId), keys.seckillPending(itemId)));
    }

    void giveBack(long itemId, long userId) {
        redis.execute(GIVE_BACK, List.of(keys.seckillStock(itemId), keys.seckillUsers(itemId)), String.valueOf(userId));
    }

    public Integer stock(long itemId) {
        String v = redis.opsForValue().get(keys.seckillStock(itemId));
        return v == null ? null : Integer.valueOf(v);
    }

    public int pending(long itemId) {
        String v = redis.opsForValue().get(keys.seckillPending(itemId));
        return v == null ? 0 : Integer.parseInt(v);
    }

    /**
     * 把 Redis 的库存从 seen 改成 right，顺便清掉“名单上有、数据库里却没有单”的人。
     * 他们的单已经关了，只是还没来得及从名单里去掉，不清掉就再也不能抢。
     */
    boolean fix(long itemId, int seen, int right) {
        Set<String> gone = new HashSet<>(redis.opsForSet().members(keys.seckillUsers(itemId)));
        records.usersOf(itemId).forEach(id -> gone.remove(String.valueOf(id)));
        List<String> args = new ArrayList<>(List.of(String.valueOf(seen), String.valueOf(right)));
        args.addAll(gone);
        Long r = redis.execute(FIX, List.of(keys.seckillStock(itemId), keys.seckillPending(itemId), keys.seckillUsers(itemId)), args.toArray());
        return r != null && r == 1;
    }

    boolean bought(long itemId, long userId) {
        return Boolean.TRUE.equals(redis.opsForSet().isMember(keys.seckillUsers(itemId), String.valueOf(userId)));
    }

    /** 这次抢购现在怎么样了。没抢到的不记，过了半小时也查不到了，返回 null */
    SeckillResult result(String token) {
        Map<Object, Object> h = redis.opsForHash().entries(keys.seckillResult(token));
        if (h.isEmpty()) return null;
        String orderId = (String) h.get("orderId");
        return new SeckillResult((String) h.get("state"), token, orderId.isEmpty() ? null : Long.valueOf(orderId), (String) h.get("message"));
    }
}
