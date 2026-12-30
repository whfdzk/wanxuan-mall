package com.wanxuan.shop.boot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/** 第一次启动时自己建表、导入演示数据，学员不用装 MySQL 客户端。表已经在就什么都不做 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseBootstrap implements InitializingBean {
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final OldDataCleaner cleaner;

    @Override
    public void afterPropertiesSet() {
        Integer tables = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'seckill_record'",
                Integer.class);
        if (tables != null && tables > 0) return;
        log.info("第一次启动：建表并导入演示数据");
        // 放在建表之前：这时别的部分都还没开始工作，不会刚写进 Redis 的东西又被清掉
        cleaner.clean();
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new ClassPathResource("sql/01-schema.sql"), new ClassPathResource("sql/02-data.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(dataSource);
    }
}
