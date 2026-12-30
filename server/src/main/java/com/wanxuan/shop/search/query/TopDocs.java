package com.wanxuan.shop.search.query;

/**
 * 只留得分最高的 k 件。用户一次只看 20 件，没必要把几万件全排一遍。
 * 里面是一个小顶堆：堆顶是留下的里面最差的，新来的比它好就换掉它。
 * 得分和序号拼进一个 long：高 32 位是得分，低 32 位是序号（反过来存，同分时编号小的在前），比较一次就够。
 */
final class TopDocs {
    private final long[] heap;
    private int size;

    TopDocs(int k) {
        heap = new long[Math.max(k, 1)];
    }

    void offer(int key, int doc) {
        long packed = (long) key << 32 | (Integer.MAX_VALUE - doc);
        if (size < heap.length) {
            heap[size] = packed;
            up(size++);
        } else if (packed > heap[0]) {
            heap[0] = packed;
            down();
        }
    }

    /** 从好到差的序号。取完堆就空了 */
    int[] drain() {
        int[] docs = new int[size];
        while (size > 0) {
            docs[size - 1] = Integer.MAX_VALUE - (int) heap[0];
            heap[0] = heap[--size];
            down();
        }
        return docs;
    }

    private void up(int i) {
        while (i > 0 && heap[i] < heap[(i - 1) / 2]) {
            swap(i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }

    private void down() {
        for (int i = 0; ; ) {
            int least = i, left = i * 2 + 1, right = left + 1;
            if (left < size && heap[left] < heap[least]) least = left;
            if (right < size && heap[right] < heap[least]) least = right;
            if (least == i) return;
            swap(i, least);
            i = least;
        }
    }

    private void swap(int a, int b) {
        long t = heap[a];
        heap[a] = heap[b];
        heap[b] = t;
    }
}
