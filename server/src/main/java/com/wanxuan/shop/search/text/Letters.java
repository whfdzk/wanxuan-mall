package com.wanxuan.shop.search.text;

import java.text.Normalizer;
import java.util.Locale;

/** 分词之前先把写法统一：全角变半角、大写变小写。建索引和搜索都走这里，两边才对得上 */
public final class Letters {
    private Letters() {
    }

    public static String normalize(String text) {
        if (text == null) return "";
        // 尺寸里的乘号（80×160）统一成字母 x
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replace('×', 'x').trim();
    }

    /** 英文字母和数字。1.5 里的小数点也算，不然会切成 1 和 5 */
    static boolean isAlnum(String s, int i) {
        char c = s.charAt(i);
        if (isDigit(c) || (c >= 'a' && c <= 'z')) return true;
        return c == '.' && i > 0 && i + 1 < s.length() && isDigit(s.charAt(i - 1)) && isDigit(s.charAt(i + 1));
    }

    static boolean isHan(char c) {
        return Character.isIdeographic(c);
    }

    /** 第 i 个字符前面能不能切一刀。一串英文数字要当成整体，不能从中间切开 */
    static boolean canCut(String s, int i) {
        return i <= 0 || i >= s.length() || !(isAlnum(s, i - 1) && isAlnum(s, i));
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}
