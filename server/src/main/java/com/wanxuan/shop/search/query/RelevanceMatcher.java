package com.wanxuan.shop.search.query;

import com.wanxuan.shop.search.Expanded;
import com.wanxuan.shop.search.index.Columns;
import com.wanxuan.shop.search.index.Field;
import com.wanxuan.shop.search.index.Snapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 第三版怎么找：每个词连同义词一起找，算相关度；先要求全部命中，一件都没有再放宽 */
final class RelevanceMatcher {
    /** BM25 的两个常数。K 管“出现在很多地方”最多加多少分，B 管标题越长越吃亏的程度 */
    private static final float K = 1.2f;
    private static final float B = 0.3f;

    private final Snapshot index;
    private final float averageWords;
    private final List<Expanded> expanded = new ArrayList<>();
    private boolean relaxed;

    RelevanceMatcher(Snapshot index) {
        this.index = index;
        this.averageWords = index.averageTitleWords();
    }

    private record Found(QueryWord word, Hits hits) {
    }

    Hits match(List<QueryWord> words) {
        List<Found> found = words.stream().map(w -> new Found(w, find(w))).toList();
        if (found.isEmpty()) return new Hits(0);
        Hits strict = all(found);
        if (strict.size() > 0 || found.size() == 1) return strict;
        Hits some = relax(found);
        relaxed = some.size() > 0;
        return some;
    }

    boolean relaxed() {
        return relaxed;
    }

    List<Expanded> expanded() {
        return expanded;
    }

    private Hits all(List<Found> found) {
        // 从命中最少的词开始求交集，后面每一步要看的就少
        List<Hits> sorted = found.stream().map(Found::hits).sorted(Comparator.comparingInt(Hits::size)).toList();
        Hits result = sorted.get(0);
        for (int i = 1; i < sorted.size() && result.size() > 0; i++) result = Hits.both(result, sorted.get(i));
        return result;
    }

    /**
     * 放宽有两条底线：
     * 说了要什么东西（叫法），那就必须是它，“红色真丝炒锅”只能丢掉真丝，不能拿红裙子来凑；
     * 不认识用户要的东西（“红色冰箱”，店里没有冰箱），就老实说没有，不拿一堆红色的东西充数。
     */
    private Hits relax(List<Found> found) {
        Hits any = new Hits(0), things = new Hits(0);
        int known = 0;
        for (Found f : found) {
            if (f.hits().size() == 0) continue;
            known++;
            any = Hits.either(any, f.hits());
            if (f.word().noun()) things = Hits.better(things, f.hits());
        }
        boolean named = things.size() > 0;
        if (!named && known < found.size()) return new Hits(0);
        return any.keep(named ? things : any, (known + 1) / 2);
    }

    /** 找一个词：它自己和每个同义词都找一遍，合在一起 */
    private Hits find(QueryWord word) {
        Hits hits = new Hits(0);
        List<String> replaced = new ArrayList<>();
        for (QueryWord.Choice choice : word.choices()) {
            Hits one = find(choice);
            if (one.size() > 0 && !choice.text().equals(word.text()) && choice.text().length() > 1) replaced.add(choice.text());
            hits = Hits.better(hits, one);
        }
        if (!replaced.isEmpty()) expanded.add(new Expanded(index.dictionary().show(word.text()), replaced));
        // 稀罕程度按合在一起的件数算。各算各的话，冷门的同义词反而会得分最高
        hits.multiply(rarity(hits.size()));
        return hits;
    }

    private Hits find(QueryWord.Choice choice) {
        Hits hits = null;
        for (String term : choice.terms()) {
            Hits one = new Hits(index.atMost(term));
            index.scan(term, (doc, fields) -> one.add(doc, choice.weight() * placeScore(doc, fields), 1));
            hits = hits == null ? one : Hits.both(hits, one);
        }
        if (hits == null) return new Hits(0);
        // 同义词被切成两个词时，也只能算命中了用户的一个词
        return choice.terms().size() == 1 ? hits : asOneWord(hits, choice.terms().size());
    }

    private static Hits asOneWord(Hits hits, int terms) {
        Hits out = new Hits(hits.size());
        for (int i = 0; i < hits.size(); i++) out.add(hits.doc(i), hits.score(i) / terms, 1);
        return out;
    }

    /** BM25 的前一半：出现的地方越要紧分越高，但越加越慢；标题堆了一长串词的，打一点折扣 */
    private float placeScore(int doc, int fields) {
        Columns c = index.columnsOf(doc);
        float weight = Field.weight(fields);
        float longer = 1 - B + B * c.titleWords()[index.rowOf(doc)] / averageWords;
        return weight * (K + 1) / (weight + K * longer);
    }

    /** BM25 的后一半：有这个词的商品越少，这个词越能说明用户要什么 */
    private float rarity(int hits) {
        return (float) Math.log(1 + (index.live() - hits + 0.5) / (hits + 0.5));
    }
}
