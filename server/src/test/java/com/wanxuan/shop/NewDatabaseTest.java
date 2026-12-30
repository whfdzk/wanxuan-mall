package com.wanxuan.shop;

import com.wanxuan.shop.boot.OldDataCleaner;
import com.wanxuan.shop.config.AppProps;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** 删库重来：上一个库留在 Redis 和 data 目录里的东西要清掉，别的项目的一个都不能动 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class NewDatabaseTest {
    @Autowired OldDataCleaner cleaner;
    @Autowired StringRedisTemplate redis;
    @Autowired AppProps props;

    @Test
    void 只清自己前缀的键和旧索引() throws Exception {
        String mine = props.getRedisPrefix(), other = "other-project-test:1";
        for (int i = 0; i < 1200; i++) redis.opsForValue().set(mine + "old:" + i, "1", Duration.ofMinutes(1));
        redis.opsForValue().set(other, "1", Duration.ofMinutes(1));
        Files.createDirectories(props.searchFile().toAbsolutePath().getParent());
        Files.writeString(props.searchFile(), "旧索引");
        cleaner.clean();
        assertThat(redis.hasKey(mine + "old:0")).isFalse();
        assertThat(redis.hasKey(mine + "old:1199")).isFalse();
        assertThat(redis.hasKey(other)).isTrue();
        assertThat(Files.exists(props.searchFile())).isFalse();
        redis.delete(other);
    }
}
