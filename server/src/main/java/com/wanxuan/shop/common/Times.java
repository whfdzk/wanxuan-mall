package com.wanxuan.shop.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public final class Times {
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter COMPACT = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private Times() {
    }

    /** 数据库只存到毫秒，这里也截到毫秒，免得存进去和读出来不相等 */
    public static LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }

    public static String compact(LocalDateTime time) {
        return time.format(COMPACT);
    }
}
