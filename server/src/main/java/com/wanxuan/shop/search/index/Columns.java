package com.wanxuan.shop.search.index;

import java.util.Arrays;

/**
 * 每件商品要参与筛选、排序的数，一项一个数组，下标是商品在索引里的序号。
 * 筛选时顺着数组读下去，比一件商品一个对象省内存，也快。
 *
 * @param brands     品牌在 Brands 里的编号
 * @param colors     颜色大类，一种占一个二进制位
 * @param titleWords 标题有几个词，算相关度用
 */
public record Columns(long[] ids, int[] categories, int[] brands, short[] colors, int[] prices, int[] sales,
                      byte[] titleWords) {
    static Columns ofSize(int n) {
        return new Columns(new long[n], new int[n], new int[n], new short[n], new int[n], new int[n], new byte[n]);
    }

    public int size() {
        return ids.length;
    }

    Columns resize(int n) {
        return new Columns(Arrays.copyOf(ids, n), Arrays.copyOf(categories, n), Arrays.copyOf(brands, n),
                Arrays.copyOf(colors, n), Arrays.copyOf(prices, n), Arrays.copyOf(sales, n), Arrays.copyOf(titleWords, n));
    }

    /** 把 from 里的第 i 件抄到自己的第 to 件 */
    void copy(int to, Columns from, int i) {
        ids[to] = from.ids[i];
        categories[to] = from.categories[i];
        brands[to] = from.brands[i];
        colors[to] = from.colors[i];
        prices[to] = from.prices[i];
        sales[to] = from.sales[i];
        titleWords[to] = from.titleWords[i];
    }

    /** 每件商品占的字节数加起来 */
    long bytes() {
        return size() * (8L + 4 + 4 + 2 + 4 + 4 + 1);
    }
}
