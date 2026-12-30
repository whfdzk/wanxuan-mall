package com.wanxuan.shop.seckill;

import com.wanxuan.shop.bench.BenchData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 下单线程写完数据库、正要改 Redis 时断了一下：不重启也要能自己接着处理，不能让人一直排队 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = "app.redis-prefix=sp-test-crash:")
@ActiveProfiles("test")
@DirtiesContext
class WorkerCrashTest {
    @Autowired BenchData data;
    @Autowired SeckillService seckill;
    @Autowired SeckillItemMapper items;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean SeckillCache cache;

    @AfterEach
    void 收拾() {
        data.cleanup();
    }

    @Test
    void 改Redis时断了一下_消息会再处理一遍_不多不少正好一单() throws Exception {
        jdbc.update("INSERT IGNORE INTO category (id, parent_id, name, art, sort) VALUES (1, 0, '服饰', 'dress', 1), (11, 1, '连衣裙', 'dress', 11)");
        List<BenchData.BenchUser> users = data.users(1);
        BenchData.BenchItem item = data.seckill(1);
        Mockito.doThrow(new RedisSystemException("假装 Redis 断了", null)).doCallRealMethod().when(cache).finish(Mockito.any(), Mockito.any(), Mockito.any());
        long userId = users.get(0).userId();
        SeckillResult r = seckill.buy(new BuyCmd(item.itemId(), userId, "crash", users.get(0).addressId()));
        for (int i = 0; i < 100 && "QUEUING".equals(r.state()); i++) {
            Thread.sleep(100);
            r = seckill.result(userId, r.token());
        }
        assertThat(r.state()).isEqualTo("DONE");
        assertThat(cache.pending(item.itemId())).isZero();
        assertThat(cache.stock(item.itemId())).isZero();
        assertThat(items.selectById(item.itemId()).getStock()).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, userId)).isEqualTo(1);
    }
}
