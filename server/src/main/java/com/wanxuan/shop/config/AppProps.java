package com.wanxuan.shop.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * application.yml 里 app 开头的配置。
 * 五个亮点模块的版本号放在这里，管理端“版本开关”页面改的也是这个对象，改完马上生效。
 */
@Data
@ConfigurationProperties("app")
public class AppProps {
    private Module seckill = new Module();
    private Module search = new Module();
    private Module spec = new Module();
    private Module price = new Module();
    private Module order = new Module();

    private int holdSeconds = 900;
    private int seckillHoldSeconds = 300;
    private int scanSeconds = 30;
    private String redisPrefix = "sp:";
    private int demoProducts = 30000;
    private boolean prepareOnStart = true;
    private boolean benchEnabled = false;
    /** 搜索索引存在哪个目录 */
    private String dataDir = "data";

    public Path searchFile() {
        return Path.of(dataDir, "search.idx");
    }

    private Pay pay = new Pay();
    private Ai ai = new Ai();

    @Data
    public static class Module {
        /** volatile：管理端改了以后，正在跑的线程要马上看到 */
        private volatile int version = 3;
    }

    @Data
    public static class Pay {
        private String signKey = "demo-sign-key";
    }

    @Data
    public static class Ai {
        private String baseUrl;
        private String model;
        private String apiKey;
    }
}
