package com.wanxuan.shop.search.index;

import java.time.LocalDateTime;

/** 这份索引是什么时候、照着数据库的哪个状态建的 */
public record Meta(Stamp stamp, long buildMs, LocalDateTime builtAt) {
    /** 商品表当时的样子：有几行、最后改动是什么时候、最大编号。下次启动时拿来比，一样就说明索引还能用 */
    public record Stamp(long rows, LocalDateTime lastUpdate, long maxId) {
    }
}
