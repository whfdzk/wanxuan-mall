package com.wanxuan.shop.search.index;

/** 一个词出现在商品的哪些地方。每个地方占一个二进制位，一个字节就能记全，几处都出现就加在一起 */
public final class Field {
    public static final int TITLE = 1;
    public static final int CATEGORY = 2;
    public static final int BRAND = 4;
    public static final int COLOR = 8;
    public static final int ATTR = 16;
    public static final int ANY = 31;

    /** 不同位置的分量。标题和类目说的是“这是什么”，最重；属性只是顺带一提，最轻 */
    private static final float[] WEIGHTS = new float[ANY + 1];

    static {
        for (int mask = 0; mask <= ANY; mask++) {
            WEIGHTS[mask] = part(mask, TITLE, 3) + part(mask, CATEGORY, 3) + part(mask, BRAND, 3)
                    + part(mask, COLOR, 2) + part(mask, ATTR, 1);
        }
    }

    private Field() {
    }

    private static float part(int mask, int field, float weight) {
        return (mask & field) != 0 ? weight : 0;
    }

    public static float weight(int mask) {
        return WEIGHTS[mask];
    }
}
