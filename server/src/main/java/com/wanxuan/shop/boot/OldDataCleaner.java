package com.wanxuan.shop.boot;

import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据库是新建的，Redis 和 data 目录里却可能还留着上一个库的东西。
 * 新库的编号又从头开始，会和旧的撞上：新的 5 号订单刚下，就被旧的“5 号到点了”关掉；新一场秒杀还没开抢，Redis 里就写着抢完了；
 * 拿着旧的登录凭证，会直接变成新库里同编号的那个人。所以建库时先清干净。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OldDataCleaner {
    private static final int BATCH = 500;
    private final StringRedisTemplate redis;
    private final AppProps props;

    public void clean() {
        int n = clearRedis();
        if (n > 0) log.info("数据库是新建的，清掉 Redis 里 {} 个旧键", n);
        try {
            if (Files.deleteIfExists(props.searchFile())) log.info("数据库是新建的，旧的搜索索引不要了");
        } catch (IOException e) {
            log.warn("旧的搜索索引删不掉：{}", e.getMessage());
        }
    }

    /** 只清自己前缀的键，同一个 Redis 里别的项目不受影响。用 SCAN 一批一批找，不会卡住 Redis */
    public int clearRedis() {
        List<String> found = new ArrayList<>();
        try (Cursor<String> cursor = redis.scan(ScanOptions.scanOptions().match(props.getRedisPrefix() + "*").count(BATCH).build())) {
            cursor.forEachRemaining(found::add);
        }
        for (int i = 0; i < found.size(); i += BATCH) redis.delete(found.subList(i, Math.min(found.size(), i + BATCH)));
        return found.size();
    }
}
