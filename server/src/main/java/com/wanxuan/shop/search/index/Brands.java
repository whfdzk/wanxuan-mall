package com.wanxuan.shop.search.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 品牌名 ↔ 编号。商品上只存编号；编号只增加、不变动，合并索引时就不用改 */
public final class Brands {
    private final List<String> names = new ArrayList<>();
    private final Map<String, Integer> codes = new HashMap<>();

    public static Brands of(List<String> names) {
        Brands b = new Brands();
        names.forEach(b::codeOrAdd);
        return b;
    }

    /** 加新品牌之前先抄一份，正在查询的人手里那份不能动 */
    Brands copy() {
        return of(names);
    }

    int codeOrAdd(String name) {
        return codes.computeIfAbsent(name, k -> {
            names.add(k);
            return names.size() - 1;
        });
    }

    /** 没有这个品牌返回 -1 */
    public int code(String name) {
        return codes.getOrDefault(name, -1);
    }

    public String name(int code) {
        return names.get(code);
    }

    public int size() {
        return names.size();
    }

    public List<String> names() {
        return List.copyOf(names);
    }
}
