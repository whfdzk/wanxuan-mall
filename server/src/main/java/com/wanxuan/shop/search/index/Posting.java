package com.wanxuan.shop.search.index;

import java.util.Arrays;

/**
 * 倒排表里的一行：某个词 → 哪些商品有它、出现在哪些地方。
 * docs 从小到大排好，两个词求交集时一起往后走一遍就行。
 * 用 int[] 和 byte[]，一条占 5 个字节；换成 List<Integer> 要 20 多个字节，几百万条差出一百多 MB。
 */
public record Posting(int[] docs, byte[] fields) {
    public int size() {
        return docs.length;
    }

    /** 边建边长的版本，最后裁到刚好的大小 */
    static final class Growing {
        private int[] docs;
        private byte[] fields;
        private int size;

        Growing(int capacity) {
            docs = new int[Math.max(4, capacity)];
            fields = new byte[docs.length];
        }

        void add(int doc, int mask) {
            if (size == docs.length) {
                int bigger = size + (size >> 1);
                docs = Arrays.copyOf(docs, bigger);
                fields = Arrays.copyOf(fields, bigger);
            }
            docs[size] = doc;
            fields[size++] = (byte) mask;
        }

        int size() {
            return size;
        }

        Posting done() {
            return new Posting(Arrays.copyOf(docs, size), Arrays.copyOf(fields, size));
        }
    }
}
