package com.wanxuan.shop.search;

import com.wanxuan.shop.common.R;
import com.wanxuan.shop.config.AppProps;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.ProductCard;
import com.wanxuan.shop.product.Colors;
import com.wanxuan.shop.product.ProductCards;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {
    /** 搜索框里没人会打这么长，超过的多半是乱来，截掉 */
    private static final int MAX_LENGTH = 50;
    /** 没人会翻到第 100 页以后，翻得越深越费劲 */
    private static final int MAX_PAGE = 100;

    private final SearchService search;
    private final FlatSearch flat;
    private final ProductCards cards;
    private final Categories categories;
    private final AppProps props;

    public record View(int version, double costMs, long total, List<ProductCard> items, Facets facets, List<String> words,
                       List<Expanded> expanded, boolean relaxed) {
    }

    @GetMapping
    public R<View> search(@RequestParam(defaultValue = "") String q, Long categoryId,
                          @RequestParam(required = false) List<String> brands, @RequestParam(required = false) List<String> colors,
                          Integer priceMin, Integer priceMax, @RequestParam(defaultValue = "default") String sort,
                          @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        SearchQuery query = new SearchQuery(cutLong(q), categoryId, brands, colors, priceMin, priceMax, sort,
                Math.min(page, MAX_PAGE), Math.min(size, 100));
        if (props.getSpec().getVersion() == 1) return R.ok(flatView(query));
        SearchResult r = search.search(query);
        return R.ok(new View(r.version(), r.costMs(), r.total(), cards.of(r.ids(), wantedColors(colors, r.words())), r.facets(), r.words(), r.expanded(), r.relaxed()));
    }

    /** 用户在找什么颜色：筛选里勾的，加上搜索词里写的。商品有好几种颜色时，图上画他要的那种 */
    private static Set<String> wantedColors(List<String> chosen, List<String> words) {
        Set<String> wanted = new HashSet<>(chosen == null ? List.of() : chosen);
        for (String w : words) if (Colors.all().contains(w)) wanted.add(Colors.family(w));
        return wanted;
    }

    /** 规格模块第一版，没有“一件商品”的概念，搜索只能按规格一行行地查 */
    private View flatView(SearchQuery q) {
        Set<Long> scope = q.categoryId() == null ? Set.of() : categories.withChildren(q.categoryId());
        FlatSearch.Page p = flat.search(q, scope);
        return new View(1, p.costMs(), p.total(), p.items(), Facets.EMPTY, List.of(), List.of(), false);
    }

    @GetMapping("/suggest")
    public R<List<String>> suggest(@RequestParam(defaultValue = "") String q) {
        return R.ok(search.suggest(cutLong(q)));
    }

    private static String cutLong(String q) {
        return q.length() > MAX_LENGTH ? q.substring(0, MAX_LENGTH) : q;
    }
}
