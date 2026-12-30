package com.wanxuan.shop.price;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 算价过程中的草稿纸：每一行现在还剩多少钱、已经摊到哪些优惠 */
class Working {
    private final List<PriceItem> items;
    private final int[] rest;
    private final List<List<Priced.Cut>> cuts = new ArrayList<>();
    private final List<Priced.Step> steps = new ArrayList<>();

    Working(List<PriceItem> items) {
        this.items = items;
        this.rest = items.stream().mapToInt(PriceItem::origin).toArray();
        items.forEach(i -> cuts.add(new ArrayList<>()));
    }

    List<PriceItem> items() {
        return items;
    }

    int origin() {
        return items.stream().mapToInt(PriceItem::origin).sum();
    }

    int total() {
        int sum = 0;
        for (int r : rest) sum += r;
        return sum;
    }

    /** 参加某种优惠的商品，现在一共还剩多少钱 */
    int sum(Scope scope) {
        int sum = 0;
        for (int i = 0; i < rest.length; i++) if (covers(scope, i)) sum += rest[i];
        return sum;
    }

    boolean covers(Scope scope, int i) {
        return scope.covers(items.get(i).productId(), items.get(i).categoryId());
    }

    /** 只减在某一行上，打折用 */
    void cutLine(int i, String rule, int amount) {
        if (amount <= 0) return;
        rest[i] -= amount;
        cuts.get(i).add(new Priced.Cut(rule, amount));
    }

    void step(String rule, String text, int amount) {
        if (amount > 0) steps.add(new Priced.Step(rule, text, amount));
    }

    /**
     * 把一笔优惠按金额比例分到参加的商品上，加起来必须正好等于 amount。
     * 先每行按比例取整，除不尽的零头，一分一分补给“被舍掉最多”的那几行。
     */
    void share(Scope scope, String rule, int amount) {
        int base = sum(scope);
        if (amount <= 0 || base <= 0) return;
        List<Integer> joined = new ArrayList<>();
        long[] lost = new long[rest.length];
        int[] part = new int[rest.length];
        int given = 0;
        for (int i = 0; i < rest.length; i++) {
            if (!covers(scope, i) || rest[i] == 0) continue;
            long exact = (long) amount * rest[i];
            part[i] = (int) (exact / base);
            lost[i] = exact % base;
            given += part[i];
            joined.add(i);
        }
        joined.sort((a, b) -> Long.compare(lost[b], lost[a]));
        // 零头总数一定小于行数，所以每行最多补 1 分；补完也不会超过这行剩下的钱
        for (int k = 0; given < amount; k++, given++) part[joined.get(k)]++;
        for (int i : joined) cutLine(i, rule, part[i]);
    }

    List<Priced.Line> lines() {
        List<Priced.Line> list = new ArrayList<>();
        for (int i = 0; i < rest.length; i++) list.add(new Priced.Line(items.get(i), List.copyOf(cuts.get(i)), rest[i]));
        return list;
    }

    List<Priced.Step> steps() {
        return List.copyOf(steps);
    }
}
