package com.wanxuan.shop.auth;

import com.wanxuan.shop.common.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/** 登录凭证放 Redis：退出时删掉就立刻失效，后端重启也不用重新登录 */
@Component
@RequiredArgsConstructor
public class TokenStore {
    private static final Duration TTL = Duration.ofDays(7);
    private final StringRedisTemplate redis;
    private final RedisKeys keys;

    public String create(long userId, String role) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(keys.token(token), userId + "," + role, TTL);
        return token;
    }

    public Login.LoginUser find(String token) {
        if (token == null || token.isBlank()) return null;
        String value = redis.opsForValue().get(keys.token(token));
        if (value == null) return null;
        String[] parts = value.split(",");
        return new Login.LoginUser(Long.parseLong(parts[0]), parts[1]);
    }

    public void remove(String token) {
        if (token != null) redis.delete(keys.token(token));
    }
}
