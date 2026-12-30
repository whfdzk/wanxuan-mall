package com.wanxuan.shop.search.query;

import java.util.Arrays;

/**
 * 一批命中的商品：序号从小到大，配上得分和命中了几个词。
 * 合并两批都是两个指针一起往后走，每件只看一次。
 */
final class Hits {
    private int[] docs;
    private float[] scores;
    private byte[] words;
    private int size;

    Hits(int capacity) {
        docs = new int[Math.max(capacity, 4)];
        scores = new float[docs.length];
        words = new byte[docs.length];
    }

    void add(int doc, float score, int wordCount) {
        if (size == docs.length) {
            docs = Arrays.copyOf(docs, size * 2);
            scores = Arrays.copyOf(scores, size * 2);
            words = Arrays.copyOf(words, size * 2);
        }
        docs[size] = doc;
        scores[size] = score;
        words[size++] = (byte) wordCount;
    }

    private void addFrom(Hits from, int i) {
        add(from.docs[i], from.scores[i], from.words[i]);
    }

    int size() {
        return size;
    }

    int doc(int i) {
        return docs[i];
    }

    float score(int i) {
        return scores[i];
    }

    int words(int i) {
        return words[i];
    }

    void multiply(float times) {
        for (int i = 0; i < size; i++) scores[i] *= times;
    }

    /** 两边都有的才留下，得分相加、命中词数相加 */
    static Hits both(Hits a, Hits b) {
        Hits out = new Hits(Math.min(a.size, b.size));
        for (int i = 0, j = 0; i < a.size && j < b.size; ) {
            if (a.docs[i] < b.docs[j]) i++;
            else if (a.docs[i] > b.docs[j]) j++;
            else {
                out.add(a.docs[i], a.scores[i] + b.scores[j], a.words[i] + b.words[j]);
                i++;
                j++;
            }
        }
        return out;
    }

    /** 两个词，命中一个就留下；两个都命中的，得分和词数相加 */
    static Hits either(Hits a, Hits b) {
        return union(a, b, true);
    }

    /** 同一个词的两种写法，命中哪种都只算一个词，得分取高的 */
    static Hits better(Hits a, Hits b) {
        return union(a, b, false);
    }

    private static Hits union(Hits a, Hits b, boolean sum) {
        if (a.size == 0) return b;
        if (b.size == 0) return a;
        Hits out = new Hits(a.size + b.size);
        int i = 0, j = 0;
        while (i < a.size && j < b.size) {
            if (a.docs[i] < b.docs[j]) out.addFrom(a, i++);
            else if (a.docs[i] > b.docs[j]) out.addFrom(b, j++);
            else {
                if (sum) out.add(a.docs[i], a.scores[i] + b.scores[j], a.words[i] + b.words[j]);
                else out.add(a.docs[i], Math.max(a.scores[i], b.scores[j]), a.words[i]);
                i++;
                j++;
            }
        }
        while (i < a.size) out.addFrom(a, i++);
        while (j < b.size) out.addFrom(b, j++);
        return out;
    }

    /** 只留下也在 other 里、并且至少命中 minWords 个词的 */
    Hits keep(Hits other, int minWords) {
        Hits out = new Hits(Math.min(size, other.size));
        for (int i = 0, j = 0; i < size && j < other.size; ) {
            if (docs[i] < other.docs[j]) i++;
            else if (docs[i] > other.docs[j]) j++;
            else {
                if (words[i] >= minWords) out.addFrom(this, i);
                i++;
                j++;
            }
        }
        return out;
    }
}
