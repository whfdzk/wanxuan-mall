package com.wanxuan.shop.home;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductCard;
import com.wanxuan.shop.product.ProductCards;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.seckill.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class HomeController {
    private static final int HOT = 20;
    private final Categories categories;
    private final ProductMapper products;
    private final ProductCards cards;
    private final SeckillService seckill;

    public record Home(List<Categories.Node> categories, SeckillService.EventView seckill, List<ProductCard> hot) {
    }

    @GetMapping("/api/home")
    public R<Home> home() {
        return R.ok(new Home(categories.tree(), seckill.current(Login.userIdOrNull()), hot()));
    }

    /** 按销量排，但同一个类目最多两件，不然首页会全是同一种东西 */
    private List<ProductCard> hot() {
        Map<Long, Integer> seen = new HashMap<>();
        List<Product> top = products.selectList(Wrappers.<Product>lambdaQuery().eq(Product::getStatus, "ON")
                .orderByDesc(Product::getSales).last("LIMIT 200"));
        return top.stream().filter(p -> seen.merge(p.getCategoryId(), 1, Integer::sum) <= 2).limit(HOT)
                .map(p -> cards.card(p, null)).toList();
    }
}
