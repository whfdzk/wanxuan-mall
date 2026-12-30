package com.wanxuan.shop.search.index;

import com.wanxuan.shop.product.Colors;

import java.util.List;

/** 颜色大类只有 11 种，一种占一个二进制位，一件商品有几种颜色也只要一个 short */
public final class ColorBits {
    public static final List<String> FAMILIES = List.copyOf(Colors.FAMILIES.keySet());

    private ColorBits() {
    }

    /** 具体颜色也行，酒红会算到红色那一位；不认识的颜色跳过 */
    public static int of(List<String> colors) {
        int bits = 0;
        for (String color : colors) {
            int i = FAMILIES.indexOf(Colors.family(color));
            if (i >= 0) bits |= 1 << i;
        }
        return bits;
    }
}
