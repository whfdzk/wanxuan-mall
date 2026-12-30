package com.wanxuan.shop.ai;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.boot.Catalog;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Review;
import com.wanxuan.shop.product.ReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 评价总结：好评差评各说了什么。
 * “有几个人说”由程序数，每一条都附一句原话，点开能核对；模型只负责把数好的结果写成一句通顺的话。
 */
@Service
@RequiredArgsConstructor
public class ReviewSummary {
    private final ModelClient model;
    private final ProductMapper products;
    private final ReviewMapper reviews;
    /** 评价不变，总结就不用重写。键里带着评价条数，来了新评价自然会重新算 */
    private final Map<String, Summary> cache = new ConcurrentHashMap<>();

    public record Point(String point, int count, String quote) {
    }

    public record Summary(String mode, int total, String summary, List<Point> good, List<Point> bad) {
    }

    public Summary of(long productId) {
        Product p = products.selectById(productId);
        List<Review> all = p == null ? List.of() : reviews.selectList(Wrappers.<Review>lambdaQuery().eq(Review::getProductId, productId)
                .orderByDesc(Review::getCreatedAt).last("LIMIT 300"));
        if (all.size() < 3) return new Summary(model.mode(), all.size(), "评价还太少，暂时总结不了。", List.of(), List.of());
        if (cache.size() > 2000) cache.clear();
        return cache.computeIfAbsent(productId + "-" + all.size() + "-" + model.mode(), k -> build(p, all));
    }

    private Summary build(Product p, List<Review> all) {
        Catalog.Leaf leaf = Catalog.leaf(p.getCategoryId());
        List<Point> good = leaf == null ? List.of() : points(all, leaf.goods());
        List<Point> bad = leaf == null ? List.of() : points(all, leaf.bads());
        String text = model.chat("""
                把下面统计好的评价要点写成一段话，60 字以内，先说好的再说不好的，语气平实。
                只能用给出的要点和数字，不要加别的内容，不要劝人购买。""", facts(all.size(), good, bad));
        return new Summary(model.mode(), all.size(), text == null || text.length() > 200 ? plain(all.size(), good, bad) : text.trim(), good, bad);
    }

    /** 数一数提到这一点的有几条，附上最近的一句原话 */
    private List<Point> points(List<Review> all, List<String> words) {
        List<Point> list = new ArrayList<>();
        for (String word : words) {
            List<Review> hit = all.stream().filter(r -> r.getContent().contains(word)).toList();
            if (!hit.isEmpty()) list.add(new Point(word, hit.size(), hit.get(0).getContent()));
        }
        list.sort(Comparator.comparing(Point::count).reversed());
        return list;
    }

    private String facts(int total, List<Point> good, List<Point> bad) {
        return "一共 " + total + " 条评价。好的：" + join(good) + "。不好的：" + join(bad) + "。";
    }

    private String plain(int total, List<Point> good, List<Point> bad) {
        String a = good.isEmpty() ? "" : "大家说得最多的好处是" + join(good.subList(0, Math.min(2, good.size())));
        String b = bad.isEmpty() ? "，没什么人抱怨" : "；抱怨主要是" + join(bad.subList(0, Math.min(2, bad.size())));
        return total + " 条评价里，" + a + b + "。";
    }

    private String join(List<Point> points) {
        return points.isEmpty() ? "没有" : points.stream().map(p -> "“" + p.point() + "”（" + p.count() + " 人）").collect(Collectors.joining("、"));
    }
}
