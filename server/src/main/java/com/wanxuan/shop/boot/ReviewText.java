package com.wanxuan.shop.boot;

import java.util.List;
import java.util.Random;

/** 照底稿里的好处、坏处拼一条评价 */
final class ReviewText {
    private static final List<String> GOOD = List.of("%s，很满意。", "收到就用上了，%s。", "%s，比想的好，下次还来。", "给家里人买的，都说%s。", "第二次买了，%s。");
    private static final List<String> MIDDLE = List.of("%s，就是%s，中规中矩吧。", "整体还行，%s；不过%s。");
    private static final List<String> BAD = List.of("%s，不太推荐。", "用了几天发现%s，有点失望。", "%s，联系店家说正常，无语。");

    private ReviewText() {
    }

    static String write(Catalog.Leaf leaf, int score, Random r) {
        String good = pick(leaf.goods(), r), bad = pick(leaf.bads(), r);
        if (score == 3) return pick(MIDDLE, r).formatted(good, bad);
        if (score < 3) return pick(BAD, r).formatted(bad);
        // 有一部分好评说两个好处，四星的里面夹一句小毛病
        String more = pick(leaf.goods(), r);
        String text = r.nextBoolean() && !more.equals(good) ? good + "，" + more : good;
        String line = pick(GOOD, r).formatted(text);
        return score == 4 && r.nextInt(3) == 0 ? line + "小毛病是" + bad + "。" : line;
    }

    private static String pick(List<String> list, Random r) {
        return list.get(r.nextInt(list.size()));
    }
}
