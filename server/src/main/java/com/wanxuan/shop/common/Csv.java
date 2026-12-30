package com.wanxuan.shop.common;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/** 数据库里有几列是逗号隔开的小列表，进出都走这里 */
public final class Csv {
    private Csv() {
    }

    public static List<String> split(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static List<Long> ids(String text) {
        try {
            return split(text).stream().map(Long::parseLong).toList();
        } catch (NumberFormatException e) {
            throw new BizException(400, "编号只能是数字，用逗号隔开");
        }
    }

    public static String join(Collection<?> list) {
        return list == null ? "" : list.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
