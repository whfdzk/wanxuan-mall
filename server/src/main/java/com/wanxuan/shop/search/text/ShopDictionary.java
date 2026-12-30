package com.wanxuan.shop.search.text;

import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.product.Colors;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 词典里的词从哪来：商品底稿、数据库里的类目和品牌、同义词表 */
public final class ShopDictionary {
    /** 大家常常只写一个字：红裙、男鞋。先把这几个字认下来，长词里才拆得出它们 */
    private static final List<String> HEADS = List.of("裙", "裤", "鞋", "靴", "帽", "包", "杯", "锅", "壶", "灯", "垫", "茶");
    private static final List<String> OTHERS = List.of("通用", "新款");

    private ShopDictionary() {
    }

    public static Dictionary build(Collection<String> categories, Collection<String> brands, List<List<String>> synonyms) {
        Set<String> nouns = new HashSet<>(HEADS);
        nouns.addAll(categories);
        Set<String> words = new HashSet<>(OTHERS);
        words.addAll(brands);
        words.addAll(Colors.all());
        for (Catalog.Leaf leaf : Catalog.leaves()) {
            nouns.add(leaf.name());
            nouns.addAll(leaf.nouns());
            words.add(leaf.top());
            words.addAll(leaf.features());
            words.addAll(leaf.materials());
            words.addAll(leaf.specs());
        }
        // 一组同义词里只要有一个是东西的名字，这组就都是
        for (List<String> group : synonyms) (group.stream().anyMatch(nouns::contains) ? nouns : words).addAll(group);
        return Dictionary.of(words, nouns);
    }
}
