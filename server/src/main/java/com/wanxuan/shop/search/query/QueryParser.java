package com.wanxuan.shop.search.query;

import com.wanxuan.shop.product.Colors;
import com.wanxuan.shop.search.text.Dictionary;
import com.wanxuan.shop.search.text.Synonyms;
import com.wanxuan.shop.search.text.Tokenizer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 把用户输入的一句话变成几个词，每个词配上同义的写法 */
public final class QueryParser {
    private static final float SYNONYM_WEIGHT = 0.7f;
    /** 口语里没有信息的词，留着只会让“全部命中”变得不可能 */
    private static final Set<String> SKIP = Set.of("的", "了", "款", "色", "系", "深", "浅", "买", "想买", "我想", "我", "想", "要",
            "找", "求", "有", "有没有", "给", "用", "和", "一个", "一条", "一件", "一双", "一只", "一把", "一套", "适合", "推荐",
            "好看", "便宜", "那种", "什么", "哪种");

    private final Dictionary dictionary;
    private final Synonyms synonyms;
    /** 切用户的话用的：索引的词典，再加上最新的同义词和上面那些口语词 */
    private final Tokenizer forQuery;
    /** 把一种写法换成索引里的词用的：必须和建索引时同一本词典 */
    private final Tokenizer forIndex;

    public QueryParser(Dictionary dictionary, Synonyms synonyms) {
        this.dictionary = dictionary;
        this.synonyms = synonyms;
        Set<String> more = new HashSet<>(synonyms.words());
        more.addAll(SKIP);
        // 只说一个“红”字也要认得，后面当成“红色”
        Colors.FAMILIES.keySet().forEach(c -> more.add(c.substring(0, 1)));
        this.forQuery = new Tokenizer(dictionary.plus(more));
        this.forIndex = new Tokenizer(dictionary);
    }

    public List<QueryWord> parse(String q) {
        List<QueryWord> words = new ArrayList<>();
        for (String text : forQuery.longest(q)) if (!SKIP.contains(text)) words.add(word(text));
        return words;
    }

    private QueryWord word(String text) {
        String base = Colors.FAMILIES.containsKey(text + "色") ? text + "色" : text;
        List<QueryWord.Choice> choices = new ArrayList<>();
        choices.add(choice(base, 1));
        for (String other : synonyms.of(base)) choices.add(choice(other, SYNONYM_WEIGHT));
        // “杯子”和“保温杯”说的是一类东西：去掉虚的“子”，用“杯”再找一遍
        String head = base.endsWith("子") ? dictionary.headOf(base) : null;
        if (head != null) choices.add(choice(head, SYNONYM_WEIGHT));
        boolean noun = dictionary.isNoun(base) || synonyms.of(base).stream().anyMatch(dictionary::isNoun);
        return new QueryWord(text, choices, noun);
    }

    private QueryWord.Choice choice(String text, float weight) {
        return new QueryWord.Choice(text, forIndex.longest(text), weight);
    }

    String show(String word) {
        return dictionary.show(word);
    }
}
