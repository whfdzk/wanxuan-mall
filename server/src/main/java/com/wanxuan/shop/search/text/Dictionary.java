package com.wanxuan.shop.search.text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 分词用的词典，建好就不再改。
 * “叫法”是指东西名字的词（连衣裙、跑鞋），和“显瘦”“纯色”这种形容词分开记：放宽条件时，形容词能丢，东西不能换。
 */
public final class Dictionary {
    /** 统一写法 → 原来的写法，如 t恤 → T恤。比较用前者，显示用后者 */
    private final Map<String, String> words = new LinkedHashMap<>();
    private final Set<String> nouns = new HashSet<>();
    /** 长词里包着哪些短词：蓝牙耳机 → 耳机 */
    private final Map<String, List<String>> parts = new HashMap<>();
    private int longest = 1;

    public static Dictionary of(Collection<String> words, Collection<String> nouns) {
        Dictionary d = new Dictionary();
        words.forEach(d::put);
        for (String noun : nouns) {
            d.put(noun);
            d.nouns.add(Letters.normalize(noun));
        }
        for (String word : d.words.keySet()) {
            List<String> inside = d.findParts(word);
            if (!inside.isEmpty()) d.parts.put(word, inside);
        }
        return d;
    }

    /** 在这本词典上再加一些词，得到一本新的，原来的不动 */
    public Dictionary plus(Collection<String> more) {
        Dictionary d = new Dictionary();
        words.values().forEach(d::put);
        more.forEach(d::put);
        d.nouns.addAll(nouns);
        return d;
    }

    private void put(String word) {
        String key = Letters.normalize(word);
        if (key.isEmpty()) return;
        words.putIfAbsent(key, word.trim());
        longest = Math.max(longest, key.length());
    }

    private List<String> findParts(String word) {
        Set<String> found = new LinkedHashSet<>();
        for (int from = 0; from < word.length(); from++) {
            for (int to = from + 2; to <= word.length(); to++) {
                if (to - from == word.length() || !Letters.canCut(word, from) || !Letters.canCut(word, to)) continue;
                String part = word.substring(from, to);
                if (words.containsKey(part)) found.add(part);
            }
        }
        String head = headOf(word);
        if (head != null) found.add(head);
        return List.copyOf(found);
    }

    /**
     * 中文里东西的名字多半落在最后一个字上：碎花裙 → 裙，跑步鞋 → 鞋；“子”是虚的，裤子 → 裤。
     * 只对“叫法”这样拆。“不沾杯”是口红的特点，拆出一个“杯”，搜杯子就会冒出口红。
     */
    public String headOf(String word) {
        if (!nouns.contains(word) || word.length() < 2) return null;
        int end = word.endsWith("子") ? word.length() - 1 : word.length();
        String head = word.substring(end - 1, end);
        return nouns.contains(head) ? head : null;
    }

    public boolean contains(String word) {
        return words.containsKey(word);
    }

    public boolean isNoun(String word) {
        return nouns.contains(word);
    }

    List<String> partsOf(String word) {
        return parts.getOrDefault(word, List.of());
    }

    /** 显示给人看的写法 */
    public String show(String word) {
        return words.getOrDefault(word, word);
    }

    int longest() {
        return longest;
    }

    public int size() {
        return words.size();
    }

    /** 存盘用 */
    public List<String> allWords() {
        return new ArrayList<>(words.values());
    }

    public List<String> allNouns() {
        return nouns.stream().map(this::show).sorted().toList();
    }
}
