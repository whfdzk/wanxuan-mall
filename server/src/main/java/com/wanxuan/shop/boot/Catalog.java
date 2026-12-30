package com.wanxuan.shop.boot;

import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.product.Category;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 读 demo/catalog.txt 这份商品底稿。类目编号按出现的顺序排：一级 1 到 10，二级从 11 开始 */
public final class Catalog {
    /**
     * @param nouns     标题里的几种叫法，第一个是标准叫法
     * @param specName  除了颜色还有什么规格，没有就是空的
     * @param specs     这种规格有哪几个值
     * @param minYuan   价格区间
     */
    public record Leaf(long id, long topId, String top, String name, String art, List<String> nouns, List<String> features,
                       List<String> materials, String specName, List<String> specs, int minYuan, int maxYuan,
                       boolean colorful, List<String> goods, List<String> bads) {
    }

    private static final List<String> CLOTHES = List.of("S", "M", "L", "XL", "XXL");
    private static final List<String> SHOES = List.of("36", "37", "38", "39", "40", "41", "42", "43");
    private static final Catalog INSTANCE = load();
    private final List<Leaf> leaves = new ArrayList<>();
    private final Map<String, Long> tops = new LinkedHashMap<>();

    private Catalog() {
    }

    public static List<Leaf> leaves() {
        return INSTANCE.leaves;
    }

    public static Leaf leaf(long categoryId) {
        return INSTANCE.leaves.stream().filter(l -> l.id() == categoryId).findFirst().orElse(null);
    }

    /** 建表后写进 category 表的内容 */
    static List<Category> categories() {
        List<Category> list = new ArrayList<>();
        INSTANCE.tops.forEach((name, id) -> list.add(category(id, 0, name,
                INSTANCE.leaves.stream().filter(l -> l.topId() == id).findFirst().orElseThrow().art())));
        INSTANCE.leaves.forEach(l -> list.add(category(l.id(), l.topId(), l.name(), l.art())));
        return list;
    }

    private static Category category(long id, long parentId, String name, String art) {
        Category c = new Category();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        c.setArt(art);
        c.setSort((int) id);
        return c;
    }

    private static Catalog load() {
        Catalog catalog = new Catalog();
        try (InputStream in = Catalog.class.getResourceAsStream("/demo/catalog.txt")) {
            List<String> lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(l -> !l.isBlank() && !l.startsWith("#")).toList();
            lines.forEach(l -> catalog.tops.putIfAbsent(l.split("[|]")[0], catalog.tops.size() + 1L));
            long id = catalog.tops.size() + 1L;
            for (String line : lines) catalog.leaves.add(parse(line, id++, catalog.tops));
        } catch (IOException e) {
            throw new IllegalStateException("读不到商品底稿", e);
        }
        return catalog;
    }

    private static Leaf parse(String line, long id, Map<String, Long> tops) {
        String[] f = line.split("[|]");
        String[] price = f[7].split("-"), words = f[9].split(";");
        String[] spec = f[6].split(":");
        List<String> specs = switch (spec[0]) {
            case "衣码" -> CLOTHES;
            case "鞋码" -> SHOES;
            case "无" -> List.of();
            default -> List.of(spec[1].split("/"));
        };
        String specName = switch (spec[0]) {
            case "衣码", "鞋码" -> "尺码";
            case "无" -> "";
            default -> spec[0];
        };
        return new Leaf(id, tops.get(f[0]), f[0], f[1], f[2], Csv.split(f[3]), Csv.split(f[4]), Csv.split(f[5]), specName, specs,
                Integer.parseInt(price[0]), Integer.parseInt(price[1]), "1".equals(f[8]), Csv.split(words[0]), Csv.split(words[1]));
    }
}
