package com.wanxuan.shop.common;

import java.util.List;

public record PageResult<T>(long total, List<T> items) {
    /** 拼在 SQL 最后的 LIMIT。page 从 1 数，size 限制在 100 以内，防止有人一次把整张表拉走 */
    public static String limit(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        // 页码是用户传的，可能大得离谱，用 long 乘才不会溢出成负数
        long offset = (Math.max(page, 1) - 1L) * safeSize;
        return "LIMIT " + offset + "," + safeSize;
    }
}
