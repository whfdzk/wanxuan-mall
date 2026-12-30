package com.wanxuan.shop.boot;

import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.search.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 启动后的准备工作：第一次要造商品，然后读搜索索引、摆好秒杀场次 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class StartupRunner {
    private final DemoSeeder demo;
    private final SearchService search;
    private final SeckillDemo seckill;
    private final AppProps props;
    private volatile boolean ready = false;

    @EventListener(ApplicationReadyEvent.class)
    public void prepare() {
        if (!props.isPrepareOnStart()) return;
        long start = System.currentTimeMillis();
        demo.seedIfEmpty();
        search.loadOrBuild();
        seckill.start();
        ready = true;
        log.info("准备好了，用了 {} 毫秒", System.currentTimeMillis() - start);
    }

    /** 启动脚本靠它判断能不能打开页面了 */
    @GetMapping("/api/ping")
    public R<Map<String, Boolean>> ping() {
        return R.ok(Map.of("ready", ready));
    }
}
