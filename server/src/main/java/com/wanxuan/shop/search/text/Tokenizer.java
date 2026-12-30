package com.wanxuan.shop.search.text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 把一句话切成词。
 * 从左往右、从右往左各切一遍，每次都取词典里最长的词，再挑切得好的那一种。
 * 词典里没有的汉字两个两个切（鲨鱼裤 → 鲨鱼、裤，“鲨鱼”是词典里有的），至少不会一个字也搜不到。
 */
public final class Tokenizer {
    private final Dictionary dictionary;

    public Tokenizer(Dictionary dictionary) {
        this.dictionary = dictionary;
    }

    private record Piece(String text, boolean known) {
    }

    /** 搜索时用：只要最长的词。搜“碎花裙”就是要碎花裙，不再拆出“裙”，免得把别的裙子排到前面 */
    public List<String> longest(String text) {
        Set<String> words = new LinkedHashSet<>();
        for (String run : runs(Letters.normalize(text))) words.addAll(join(cut(run)));
        return List.copyOf(words);
    }

    /** 建索引时用：长词和它里面的短词都记上。这样标题写“蓝牙耳机”，搜“耳机”也能直接找到 */
    public List<String> all(String text) {
        Set<String> words = new LinkedHashSet<>();
        for (String word : longest(text)) {
            words.add(word);
            words.addAll(dictionary.partsOf(word));
        }
        return List.copyOf(words);
    }

    /** 标点、空格处断开 */
    private List<String> runs(String text) {
        List<String> runs = new ArrayList<>();
        int from = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i < text.length() && (Letters.isHan(text.charAt(i)) || Letters.isAlnum(text, i))) continue;
            if (i > from) runs.add(text.substring(from, i));
            from = i + 1;
        }
        return runs;
    }

    private List<Piece> cut(String run) {
        List<Piece> left = forward(run), right = backward(run);
        if (left.size() != right.size()) return left.size() < right.size() ? left : right;
        // 段数一样多，认识的词多的赢；还是一样就信从右往左的，中文重点在后面，这样切错得少
        return unknown(left) < unknown(right) ? left : right;
    }

    private static long unknown(List<Piece> pieces) {
        return pieces.stream().filter(p -> !p.known()).count();
    }

    private List<Piece> forward(String run) {
        List<Piece> pieces = new ArrayList<>();
        for (int from = 0; from < run.length(); ) {
            int to = Math.min(run.length(), from + dictionary.longest());
            while (to > from && !isWord(run, from, to)) to--;
            boolean known = to > from;
            if (!known) {
                to = from + 1;
                while (!Letters.canCut(run, to)) to++;
            }
            pieces.add(new Piece(run.substring(from, to), known));
            from = to;
        }
        return pieces;
    }

    private List<Piece> backward(String run) {
        List<Piece> pieces = new ArrayList<>();
        for (int to = run.length(); to > 0; ) {
            int from = Math.max(0, to - dictionary.longest());
            while (from < to && !isWord(run, from, to)) from++;
            boolean known = from < to;
            if (!known) {
                from = to - 1;
                while (!Letters.canCut(run, from)) from--;
            }
            pieces.add(new Piece(run.substring(from, to), known));
            to = from;
        }
        Collections.reverse(pieces);
        return pieces;
    }

    private boolean isWord(String run, int from, int to) {
        return Letters.canCut(run, from) && Letters.canCut(run, to) && dictionary.contains(run.substring(from, to));
    }

    /** 把连着的、不认识的单个汉字拼回一串，再两个两个切 */
    private static List<String> join(List<Piece> pieces) {
        List<String> words = new ArrayList<>();
        StringBuilder strange = new StringBuilder();
        for (Piece p : pieces) {
            if (!p.known() && Letters.isHan(p.text().charAt(0))) {
                strange.append(p.text());
                continue;
            }
            addPairs(strange, words);
            words.add(p.text());
        }
        addPairs(strange, words);
        return words;
    }

    private static void addPairs(StringBuilder strange, List<String> words) {
        if (strange.length() == 1) words.add(strange.toString());
        for (int i = 0; i + 2 <= strange.length(); i++) words.add(strange.substring(i, i + 2));
        strange.setLength(0);
    }
}
