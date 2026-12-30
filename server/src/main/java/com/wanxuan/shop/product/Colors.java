package com.wanxuan.shop.product;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 颜色分大类：酒红、砖红都算红色。筛选按大类，商品上写的是具体颜色 */
public final class Colors {
    /** 大类 → 属于它的具体颜色，第一个就是它自己 */
    public static final Map<String, List<String>> FAMILIES = new LinkedHashMap<>();
    private static final Map<String, String> FAMILY_OF = new LinkedHashMap<>();

    static {
        add("红色", "酒红", "砖红");
        add("粉色", "藕粉");
        add("橙色");
        add("黄色", "姜黄");
        add("绿色", "墨绿", "薄荷绿");
        add("蓝色", "藏青", "天蓝");
        add("紫色", "香芋紫");
        add("棕色", "卡其");
        add("白色", "米白");
        add("灰色");
        add("黑色");
    }

    private Colors() {
    }

    private static void add(String family, String... others) {
        List<String> all = new java.util.ArrayList<>(List.of(family));
        all.addAll(List.of(others));
        FAMILIES.put(family, List.copyOf(all));
        all.forEach(c -> FAMILY_OF.put(c, family));
    }

    public static List<String> all() {
        return List.copyOf(FAMILY_OF.keySet());
    }

    /** 具体颜色 → 大类，不认识的返回它自己 */
    public static String family(String color) {
        return FAMILY_OF.getOrDefault(color, color);
    }
}
