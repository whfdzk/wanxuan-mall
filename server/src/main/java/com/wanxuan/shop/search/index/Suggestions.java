package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Letters;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 联想词：输入“连”，下面提示“连衣裙”。
 * 候选是建索引时数出来的，一共一两千条，每次从头到尾比一遍也就几十微秒，用不着专门的树。
 */
public final class Suggestions {
    private static final int MAX = 8;
    /** 搭配出现得太少就不提示，点进去没几件东西 */
    private static final int MIN_COUNT = 3;

    /** @param count 有多少件商品，多的排前面 */
    public record Item(String text, int count) {
    }

    private final List<Item> items;
    private final List<String> keys;

    public Suggestions(List<Item> items) {
        this.items = List.copyOf(items);
        this.keys = items.stream().map(i -> Letters.normalize(i.text())).toList();
    }

    public List<Item> items() {
        return items;
    }

    /** 开头就对上的排前面，中间包含的排后面 */
    public List<String> find(String q) {
        String typed = Letters.normalize(q).replace(" ", "");
        if (typed.isEmpty()) return List.of();
        Set<String> found = new LinkedHashSet<>();
        for (int i = 0; i < keys.size(); i++) if (keys.get(i).startsWith(typed)) found.add(items.get(i).text());
        for (int i = 0; i < keys.size(); i++) if (keys.get(i).contains(typed)) found.add(items.get(i).text());
        return found.stream().limit(MAX).toList();
    }

    /** 建索引时顺便数：类目名、品牌，以及“颜色 + 类目”“特点 + 类目”“品牌 + 类目”这几种搭配 */
    public static final class Counter {
        private final Map<String, Integer> counts = new HashMap<>();

        public void add(SearchDoc doc) {
            String category = doc.category();
            count(category);
            count(doc.brand());
            count(doc.brand() + category);
            doc.colors().forEach(c -> count(c + category));
            for (String feature : doc.attrs().getOrDefault("特点", "").split("、")) {
                // “防晒”配“防晒霜”读着别扭，跳过
                if (!feature.isBlank() && !category.contains(feature)) count(feature + category);
            }
        }

        private void count(String text) {
            counts.merge(text, 1, Integer::sum);
        }

        /** 标题里的各种叫法（跑鞋、短裙）倒排表里数得出来，建好索引以后补进来 */
        public Suggestions build(Segment segment, List<String> nouns) {
            for (String noun : nouns) {
                Posting p = segment.posting(Letters.normalize(noun));
                if (p != null && noun.length() > 1) counts.merge(noun, p.size(), Math::max);
            }
            List<Item> items = new ArrayList<>();
            counts.forEach((text, n) -> {
                if (n >= MIN_COUNT) items.add(new Item(text, n));
            });
            items.sort(Comparator.comparingInt(Item::count).reversed().thenComparing(Item::text));
            return new Suggestions(items);
        }
    }
}
