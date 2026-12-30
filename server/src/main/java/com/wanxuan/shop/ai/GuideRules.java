package com.wanxuan.shop.ai;

import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.product.Colors;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 本地的假模型：用固定规则从一句话里找需求。没有密钥时靠它，真模型答得不对时也用它兜底 */
@Component
public class GuideRules {
    private static final Pattern RANGE = Pattern.compile("([0-9]{1,5})(?:元|块)?(?:到|至|-|~)([0-9]{1,5})(?:元|块)?");
    private static final Pattern BELOW = Pattern.compile("([0-9]{1,5})(?:元|块)?(?:钱)?(?:以内|以下|之内|内|左右)|(?:不超过|预算|低于)([0-9]{1,5})");
    private static final Pattern ABOVE = Pattern.compile("([0-9]{1,5})(?:元|块)?以上");
    /** 场合 → 搜索时换成哪些词。写不出叫什么的时候，人们常说的是要拿来干嘛 */
    private static final Map<String, String> SCENES = new LinkedHashMap<>();

    static {
        SCENES.put("露营", "帐篷");
        SCENES.put("跑步", "运动鞋 轻便");
        SCENES.put("上班", "通勤");
        SCENES.put("通勤", "通勤");
        SCENES.put("送孩子", "积木");
        SCENES.put("小朋友", "绘本");
        SCENES.put("睡觉", "抱枕 午睡");
        SCENES.put("看书", "台灯");
        SCENES.put("写作业", "台灯 护眼灯");
        SCENES.put("军训", "防晒霜 军训");
        SCENES.put("宿舍", "收纳盒");
    }

    public GuideIntent parse(String said) {
        // “200 元以内”中间爱打空格，先去掉，不然价格认不出来
        String text = said.replaceAll("[ 　]", "");
        GuideIntent intent = new GuideIntent();
        price(text, intent);
        if (text.contains("便宜") || text.contains("实惠")) intent.setSort("priceAsc");
        if (text.contains("卖得好") || text.contains("热门") || text.contains("销量")) intent.setSort("sales");
        intent.setColor(Colors.all().stream().filter(text::contains).max(Comparator.comparing(String::length)).orElse(null));
        String noun = noun(text, intent);
        for (var e : SCENES.entrySet()) {
            if (!text.contains(e.getKey())) continue;
            intent.setScene(e.getKey());
            // 已经说清楚要什么了，就只把场合当补充；没说清才用场合去猜
            if (noun == null) noun = e.getValue();
            break;
        }
        if (intent.getColor() == null) intent.setColor(colorOfOneWord(text, intent.getCategory()));
        List<String> words = new ArrayList<>();
        if (intent.getColor() != null) words.add(intent.getColor());
        words.addAll(features(text));
        if (noun != null) words.add(noun);
        intent.setKeyword(noun == null && words.isEmpty() ? null : String.join(" ", words));
        return intent;
    }

    private void price(String text, GuideIntent intent) {
        Matcher m = RANGE.matcher(text);
        if (m.find()) {
            intent.setPriceMin(Integer.parseInt(m.group(1)) * 100);
            intent.setPriceMax(Integer.parseInt(m.group(2)) * 100);
            return;
        }
        m = BELOW.matcher(text);
        if (m.find()) intent.setPriceMax(Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2)) * 100);
        m = ABOVE.matcher(text);
        if (m.find()) intent.setPriceMin(Integer.parseInt(m.group(1)) * 100);
    }

    /**
     * “红的裙子”“黑裙子”这种只说一个字的。光有这个字不算，后面要紧跟着“的”“色”或者那样东西：黑头、白菜说的都不是颜色。
     * 要的东西本来就不分颜色时也不认，不然“黑咖啡”“美白的面膜”会按颜色去搜。
     */
    private String colorOfOneWord(String text, String category) {
        Catalog.Leaf leaf = Catalog.leaves().stream().filter(l -> l.name().equals(category)).findFirst().orElse(null);
        if (leaf != null && !leaf.colorful()) return null;
        // “口红”“红茶”是东西的名字，先盖住。不然“装口红的包包”会被当成要红的包
        String rest = text;
        for (String noun : List.of("口红", "红茶", "绿茶")) {
            if (leaf == null || !leaf.nouns().contains(noun)) rest = rest.replace(noun, "，");
        }
        for (String c : Colors.FAMILIES.keySet()) {
            String word = c.substring(0, 1), said = rest;
            if (said.contains(word + "的") || said.contains(word + "色")) return c;
            if (leaf != null && leaf.nouns().stream().anyMatch(noun -> said.contains(word + noun))) return c;
        }
        return null;
    }

    /** 用户说的是哪类东西。取最长的叫法，“蓝牙耳机”比“耳机”更具体 */
    private String noun(String text, GuideIntent intent) {
        String best = null;
        for (Catalog.Leaf leaf : Catalog.leaves()) {
            for (String noun : leaf.nouns()) {
                if (text.contains(noun) && (best == null || noun.length() > best.length())) {
                    best = noun;
                    intent.setCategory(leaf.name());
                }
            }
        }
        return best;
    }

    private List<String> features(String text) {
        return Catalog.leaves().stream().flatMap(l -> l.features().stream()).distinct().filter(text::contains).limit(2).toList();
    }
}
