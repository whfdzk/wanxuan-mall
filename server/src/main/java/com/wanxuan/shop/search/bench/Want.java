package com.wanxuan.shop.search.bench;

import com.wanxuan.shop.product.Colors;
import com.wanxuan.shop.search.index.SearchDoc;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * “搜这个词，什么样的商品算对”。只看商品自己的类目、品牌、颜色、属性，不看搜索结果，
 * 这样三版用的是同一把尺子。不填的就是不限；填了的几样要都符合。
 *
 * @param category 二级类目名，符合一个就行
 * @param color    写大类（红色）就包括酒红、砖红，写具体颜色（酒红）就只要它；符合一个就行
 * @param attrs    属性。同一个属性写几个就是都要有；“甲|乙”表示有一个就行
 * @param title    标题里要有的字，符合一个就行。只用在类目分不清的时候，比如茶叶里的“绿茶”
 * @param none     店里根本没有这种东西，什么都不返回才对
 */
public record Want(List<String> category, List<String> color, List<String> brand, Map<String, List<String>> attrs,
                   List<String> title, Boolean none) {

    public boolean right(SearchDoc p) {
        if (Boolean.TRUE.equals(none)) return false;
        return (empty(category) || category.contains(p.category()))
                && (empty(color) || p.colors().stream().anyMatch(c -> color.contains(Colors.family(c)) || color.contains(c)))
                && (empty(brand) || brand.contains(p.brand()))
                && (attrs == null || attrs.entrySet().stream().allMatch(e -> hasAll(p.attrs().get(e.getKey()), e.getValue())))
                && (empty(title) || title.stream().anyMatch(p.title()::contains));
    }

    private static boolean hasAll(String value, List<String> needs) {
        if (value == null) return false;
        List<String> has = List.of(value.split("、"));
        return needs.stream().allMatch(need -> alternatives(need).anyMatch(has::contains));
    }

    private static Stream<String> alternatives(String need) {
        // “通用”的男女都能穿，要男士的、女士的，它都算对
        Stream<String> written = Arrays.stream(need.split("[|]"));
        return need.equals("男士") || need.equals("女士") ? Stream.of(need, "通用") : written;
    }

    private static boolean empty(List<String> list) {
        return list == null || list.isEmpty();
    }
}
