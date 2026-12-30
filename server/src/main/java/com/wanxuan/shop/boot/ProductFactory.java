package com.wanxuan.shop.boot;

import com.wanxuan.shop.product.Colors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 造演示商品。给一个编号就造出一件，同一个编号每次造出来都一样，所以谁跑出来的数据都相同。
 * 标题故意写得像真的：同一种东西叫法不同，颜色多半不写在标题里。搜索第一版搜不到的，正是这些。
 */
public final class ProductFactory {
    private static final List<String> BRANDS = List.of("南麓", "拾光织", "木白", "青岑", "北屿", "小满记", "云朵厂", "一叶集",
            "禾田", "山见", "麦粒", "阿笛", "简野", "白露记", "鹿鸣谷", "慢半拍", "橙子树", "海角社", "知夏", "原木匠",
            "半亩", "听雨", "三月里", "蓝山坡", "小岛屋", "四方食", "晴川", "豆蔻", "满弓", "栗子家",
            "一川", "风禾", "石榴巷", "陆拾", "棉里", "可可岭", "九格", "长桥", "灯塔里", "松间");
    private static final List<String> SEASONS = List.of("春季", "夏季", "秋季", "冬季");
    private static final List<String> PEOPLE = List.of("女士", "男士", "通用");

    private ProductFactory() {
    }

    public record SkuDraft(String specText, String color, int price, int stock) {
    }

    public record Draft(Catalog.Leaf leaf, String brand, String title, String subtitle, List<String> colors,
                        Map<String, String> attrs, List<String> specNames, List<SkuDraft> skus, int sales, double score) {
        public int minPrice() {
            return skus.stream().mapToInt(SkuDraft::price).min().orElse(0);
        }
    }

    public static Draft make(long no) {
        // 乘一个大质数，让相邻编号的随机数互不相干
        Random r = new Random(no * 1000003L + 17);
        List<Catalog.Leaf> leaves = Catalog.leaves();
        Catalog.Leaf leaf = leaves.get(r.nextInt(leaves.size()));
        String brand = brandOf(leaf, r);
        List<String> features = pick(leaf.features(), 2 + r.nextInt(2), r);
        List<String> colors = leaf.colorful() ? pick(Colors.all(), 1 + r.nextInt(leaf.specs().size() > 3 ? 4 : 3), r) : List.of();
        Map<String, String> attrs = attrs(leaf, features, r);

        String noun = r.nextInt(100) < 45 ? leaf.nouns().get(0) : leaf.nouns().get(r.nextInt(leaf.nouns().size()));
        StringBuilder title = new StringBuilder(brand).append(' ');
        // 只有三成标题写颜色，所以“红色连衣裙”光看标题会漏掉一大半
        if (!colors.isEmpty() && r.nextInt(100) < 30) title.append(colors.get(0));
        title.append(String.join("", features.subList(0, 2))).append(noun);
        if (r.nextInt(100) < 50) title.append(' ').append(attrs.get("材质"));
        if (attrs.containsKey("季节") && r.nextInt(100) < 40) title.append(' ').append(attrs.get("季节")).append("新款");

        int sales = (int) Math.min(99999, Math.exp(r.nextGaussian() * 1.8 + 4));
        double score = Math.round(Math.min(5, Math.max(3.2, 4.6 + r.nextGaussian() * 0.35)) * 10) / 10.0;
        List<String> specNames = new ArrayList<>();
        if (!colors.isEmpty()) specNames.add("颜色");
        if (!leaf.specs().isEmpty()) specNames.add(leaf.specName());
        return new Draft(leaf, brand, title.toString(), subtitle(leaf, features, r), colors, attrs, specNames,
                skus(leaf, colors, r), sales, score);
    }

    /** 每个一级类目固定用一批品牌，“南麓”不会既卖衣服又卖饼干 */
    private static String brandOf(Catalog.Leaf leaf, Random r) {
        int start = (int) ((leaf.topId() - 1) * 4);
        return BRANDS.get((start + r.nextInt(8)) % BRANDS.size());
    }

    private static Map<String, String> attrs(Catalog.Leaf leaf, List<String> features, Random r) {
        Map<String, String> attrs = new LinkedHashMap<>();
        attrs.put("材质", leaf.materials().get(r.nextInt(leaf.materials().size())));
        attrs.put("特点", String.join("、", features));
        if (leaf.topId() <= 2) {
            attrs.put("季节", SEASONS.get(r.nextInt(4)));
            attrs.put("适用", "连衣裙".equals(leaf.name()) ? "女士" : PEOPLE.get(r.nextInt(3)));
        }
        return attrs;
    }

    private static String subtitle(Catalog.Leaf leaf, List<String> features, Random r) {
        return switch (r.nextInt(3)) {
            case 0 -> features.get(features.size() - 1) + "，用过的人多半说“" + leaf.goods().get(r.nextInt(leaf.goods().size())) + "”";
            case 1 -> "店主自己也在用，" + leaf.goods().get(0);
            default -> leaf.goods().get(r.nextInt(leaf.goods().size())) + "，七天内觉得不合适可以退";
        };
    }

    private static List<SkuDraft> skus(Catalog.Leaf leaf, List<String> colors, Random r) {
        int span = leaf.maxYuan() - leaf.minYuan();
        // 便宜的多、贵的少；尾数取 9，看着像真价格
        int base = leaf.minYuan() + (int) (span * Math.pow(r.nextDouble(), 2));
        base = base / 10 * 10 + 9;
        List<String> sizes = leaf.specs().isEmpty() ? List.of("") : leaf.specs();
        if (sizes.size() > 5) {
            int from = r.nextInt(sizes.size() - 4);
            sizes = sizes.subList(from, from + 5);
        }
        List<SkuDraft> list = new ArrayList<>();
        for (String color : colors.isEmpty() ? List.of("") : colors) {
            for (int i = 0; i < sizes.size(); i++) {
                String text = color.isEmpty() ? sizes.get(i) : sizes.get(i).isEmpty() ? color : color + "/" + sizes.get(i);
                // 衣服鞋子各码一个价；容量、件数越大越贵
                int price = "尺码".equals(leaf.specName()) ? base : (int) (base * (1 + i * 0.6));
                int stock = r.nextInt(100) < 6 ? 0 : 5 + r.nextInt(300);
                list.add(new SkuDraft(text.isEmpty() ? "默认" : text, color, price * 100, stock));
            }
        }
        return list;
    }

    private static List<String> pick(List<String> from, int count, Random r) {
        List<String> copy = new ArrayList<>(from);
        Collections.shuffle(copy, r);
        return List.copyOf(copy.subList(0, Math.min(count, copy.size())));
    }
}
