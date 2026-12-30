package com.wanxuan.shop.search.text;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 同义词表，建好就不再改；管理端改了就整个换一张新的。
 * 同义词只在搜索的时候展开，不写进索引，所以改完马上生效，不用重建索引。
 */
public final class Synonyms {
    public static final Synonyms NONE = new Synonyms();
    private final Map<String, Set<String>> others = new LinkedHashMap<>();

    private Synonyms() {
    }

    /** 每一组里的词互相都算同义。一个词可以出现在几组里，结果合在一起 */
    public static Synonyms of(List<List<String>> groups) {
        Synonyms s = new Synonyms();
        for (List<String> group : groups) {
            for (String word : group) {
                Set<String> set = s.others.computeIfAbsent(Letters.normalize(word), k -> new LinkedHashSet<>());
                group.stream().filter(w -> !Letters.normalize(w).equals(Letters.normalize(word))).forEach(set::add);
            }
        }
        return s;
    }

    /** 参数是统一过写法的词，返回的是表里原来的写法 */
    public Set<String> of(String word) {
        return others.getOrDefault(word, Set.of());
    }

    public Set<String> words() {
        return others.keySet();
    }
}
