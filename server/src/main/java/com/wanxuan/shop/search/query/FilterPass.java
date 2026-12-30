package com.wanxuan.shop.search.query;

import com.wanxuan.shop.search.Facets;
import com.wanxuan.shop.search.SearchQuery;
import com.wanxuan.shop.search.index.ColorBits;
import com.wanxuan.shop.search.index.Columns;
import com.wanxuan.shop.search.index.Snapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 命中的商品一件件从这里过：符合筛选条件的留下，同时数出筛选栏上的数字。
 * <p>
 * 数的时候，每一组都不看自己那组的条件。选了“红色”以后，颜色这一组里“黑色”后面的数字
 * 应该是“改选黑色能看到几件”，不能变成 0，不然没法多选，也没法改主意。
 * 所以一件商品：全都符合，四组都数它；只有一组不符合，就只在那一组里数它；两组以上不符合，都不数。
 */
final class FilterPass {
    private static final int CATEGORY = 1, BRAND = 2, COLOR = 4, PRICE = 8;
    /** 价格分段，单位分。两头都包含，和点了以后真正去筛的条件一样，这样数字才对得上 */
    private static final int[][] PRICE_STEPS = {{0, 5000}, {5000, 10000}, {10000, 20000}, {20000, 50000}, {50000, 100000},
            {100000, Integer.MAX_VALUE}};

    private final Snapshot index;
    private final ShopView shop;
    private final Set<Long> categories;
    private final boolean[] brands;
    private final int colors;
    private final int priceMin;
    private final int priceMax;

    private final Map<Integer, int[]> categoryCounts = new HashMap<>();
    private final int[] brandCounts;
    private final int[] colorCounts = new int[ColorBits.FAMILIES.size()];
    private final int[] priceCounts = new int[PRICE_STEPS.length];

    /** @param categories 选了一级类目时，里面已经带上了它下面的二级类目；空的就是不限 */
    FilterPass(Snapshot index, SearchQuery q, Set<Long> categories, ShopView shop) {
        this.index = index;
        this.shop = shop;
        this.categories = categories;
        this.brandCounts = new int[index.brands().size()];
        this.brands = q.brands().isEmpty() ? null : new boolean[index.brands().size()];
        for (String name : q.brands()) if (index.brands().code(name) >= 0) brands[index.brands().code(name)] = true;
        this.colors = ColorBits.of(q.colors());
        this.priceMin = q.priceMin() == null ? 0 : q.priceMin();
        this.priceMax = q.priceMax() == null ? Integer.MAX_VALUE : q.priceMax();
    }

    int priceOf(int doc) {
        Columns c = index.columnsOf(doc);
        int row = index.rowOf(doc);
        return shop.finalPrice(c.ids()[row], c.categories()[row], c.prices()[row]);
    }

    /** 符合全部条件返回 true */
    boolean accept(int doc) {
        Columns c = index.columnsOf(doc);
        int row = index.rowOf(doc);
        int category = c.categories()[row], brand = c.brands()[row], colorBits = c.colors()[row], price = priceOf(doc);

        int failed = 0;
        if (!categories.isEmpty() && !categories.contains((long) category)) failed |= CATEGORY;
        if (brands != null && !brands[brand]) failed |= BRAND;
        if (colors != 0 && (colorBits & colors) == 0) failed |= COLOR;
        if (price < priceMin || price > priceMax) failed |= PRICE;

        if ((failed & ~CATEGORY) == 0) categoryCounts.computeIfAbsent(category, k -> new int[1])[0]++;
        if ((failed & ~BRAND) == 0) brandCounts[brand]++;
        if ((failed & ~COLOR) == 0) countColors(colorBits);
        if ((failed & ~PRICE) == 0) countPrice(price);
        return failed == 0;
    }

    private void countColors(int bits) {
        for (int i = 0; i < colorCounts.length; i++) if ((bits & 1 << i) != 0) colorCounts[i]++;
    }

    private void countPrice(int price) {
        for (int i = 0; i < PRICE_STEPS.length; i++) {
            if (price >= PRICE_STEPS[i][0] && price <= PRICE_STEPS[i][1]) priceCounts[i]++;
        }
    }

    Facets facets() {
        List<Facets.CategoryCount> categoryList = new ArrayList<>();
        categoryCounts.forEach((id, n) -> categoryList.add(new Facets.CategoryCount(id, shop.categoryName(id), n[0])));
        categoryList.sort(Comparator.comparingInt(Facets.CategoryCount::count).reversed()
                .thenComparing(Facets.CategoryCount::id));
        return new Facets(categoryList, named(brandCounts, index.brands().names()),
                named(colorCounts, ColorBits.FAMILIES), prices());
    }

    private static List<Facets.NameCount> named(int[] counts, List<String> names) {
        List<Facets.NameCount> list = new ArrayList<>();
        for (int i = 0; i < counts.length; i++) if (counts[i] > 0) list.add(new Facets.NameCount(names.get(i), counts[i]));
        list.sort(Comparator.comparingInt(Facets.NameCount::count).reversed().thenComparing(Facets.NameCount::name));
        return list;
    }

    private List<Facets.PriceCount> prices() {
        List<Facets.PriceCount> list = new ArrayList<>();
        for (int i = 0; i < PRICE_STEPS.length; i++) {
            int min = PRICE_STEPS[i][0], max = PRICE_STEPS[i][1];
            if (priceCounts[i] == 0) continue;
            String label = min == 0 ? max / 100 + " 元以下" : max == Integer.MAX_VALUE ? min / 100 + " 元以上"
                    : min / 100 + "–" + max / 100 + " 元";
            list.add(new Facets.PriceCount(min, max == Integer.MAX_VALUE ? null : max, label, priceCounts[i]));
        }
        return list;
    }
}
