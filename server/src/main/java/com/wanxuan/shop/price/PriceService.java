package com.wanxuan.shop.price;

import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.coupon.CouponService;
import com.wanxuan.shop.product.Categories;
import com.wanxuan.shop.product.Product;
import com.wanxuan.shop.product.ProductMapper;
import com.wanxuan.shop.product.Sku;
import com.wanxuan.shop.product.SkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 算价：把要买的东西和现在能用的优惠凑到一起，交给算价引擎。购物车、结算页、真正下单都用它，三处的数一定一样 */
@Service
@RequiredArgsConstructor
public class PriceService {
    /** 一单最多 100 万元，单位分 */
    private static final long MAX_ORDER = 100_000_000;
    private final SkuMapper skus;
    private final ProductMapper products;
    private final Categories categories;
    private final Promotions promotions;
    private final PriceEngines engines;
    private final CouponService coupons;
    private final OfferParser parser;

    public record Want(long skuId, int quantity) {
    }

    /** 要买的一行，带着商品信息 */
    public record Goods(Sku sku, Product product, int quantity) {
        PriceItem priceItem() {
            return new PriceItem(sku.getId(), product.getId(), product.getCategoryId(), sku.getPrice(), quantity);
        }
    }

    public record LineView(long skuId, long productId, String title, String specText, String art, String color, int price,
                           int quantity, int origin, List<Priced.Cut> discounts, int pay) {
    }

    public record CouponOption(long userCouponId, String name, String text, boolean usable, String reason, int save, LocalDateTime endAt) {
    }

    public record Preview(int version, int origin, int discount, int pay, Long userCouponId, List<LineView> lines,
                          List<Priced.Step> steps, List<CouponOption> coupons) {
    }

    /** 查出商品和规格，下架的、数量不对的直接报错 */
    public List<Goods> load(List<Want> wants) {
        if (wants == null || wants.isEmpty()) throw new BizException("还没有选商品");
        if (wants.size() > 50) throw new BizException("一次最多结算 50 种商品");
        if (new HashSet<>(wants.stream().map(Want::skuId).toList()).size() != wants.size()) throw new BizException("同一种规格写了两行");
        Map<Long, Sku> skuById = skus.selectByIds(wants.stream().map(Want::skuId).toList()).stream()
                .collect(Collectors.toMap(Sku::getId, s -> s));
        Map<Long, Product> productById = skuById.isEmpty() ? Map.of() : products.selectByIds(skuById.values().stream()
                .map(Sku::getProductId).distinct().toList()).stream().collect(Collectors.toMap(Product::getId, p -> p));
        List<Goods> list = new ArrayList<>();
        for (Want want : wants) {
            Sku sku = skuById.get(want.skuId());
            if (sku == null) throw new BizException("有商品已经不存在了，刷新一下再看");
            Product p = productById.get(sku.getProductId());
            if (!"ON".equals(sku.getStatus()) || !"ON".equals(p.getStatus())) throw new BizException("“" + p.getTitle() + "”已经下架了");
            if (want.quantity() < 1 || want.quantity() > 99) throw new BizException("一种商品一次可以买 1 到 99 件");
            list.add(new Goods(sku, p, want.quantity()));
        }
        // 金额用 int 存分，最多两千多万元。先拦住大得离谱的，后面加减乘都不会溢出
        if (list.stream().mapToLong(g -> (long) g.sku().getPrice() * g.quantity()).sum() > MAX_ORDER) throw new BizException("一单最多 100 万元，分开买吧");
        return list;
    }

    public Priced calculate(List<Goods> goods, Offer.Coupon coupon) {
        return engines.current().calculate(goods.stream().map(Goods::priceItem).toList(), promotions.offers(), coupon);
    }

    /** 找出要用的那张券，用不了就说明原因 */
    public CouponService.Held requireCoupon(long userId, Long userCouponId) {
        if (userCouponId == null) return null;
        return coupons.held(userId).stream().filter(h -> h.userCouponId() == userCouponId).findFirst()
                .orElseThrow(() -> new BizException("这张券用过了或者过期了，换一张吧"));
    }

    public Preview preview(long userId, List<Want> wants, Long userCouponId, boolean auto) {
        List<Goods> goods = load(wants);
        Priced without = calculate(goods, null);
        List<CouponOption> options = new ArrayList<>();
        CouponService.Held best = null;
        int bestSave = 0;
        for (CouponService.Held h : coupons.held(userId)) {
            int save = without.pay() - calculate(goods, h.offer()).pay();
            options.add(option(h, save, goods));
            if (save > bestSave) {
                best = h;
                bestSave = save;
            }
        }
        CouponService.Held use = auto ? best : requireCoupon(userId, userCouponId);
        Priced priced = use == null ? without : calculate(goods, use.offer());
        options.sort((a, b) -> b.save() - a.save());
        return view(goods, priced, use == null ? null : use.userCouponId(), options);
    }

    private CouponOption option(CouponService.Held h, int save, List<Goods> goods) {
        String reason = null;
        if (save <= 0) {
            boolean covered = goods.stream().anyMatch(g -> h.offer().scope().covers(g.product().getId(), g.product().getCategoryId()));
            reason = covered ? "没到满 " + OfferParser.yuan(h.offer().threshold()) + " 元" : "这几件商品不在使用范围里";
        }
        return new CouponOption(h.userCouponId(), h.offer().name(), parser.text(h.offer()), save > 0, reason, save, h.coupon().getEndAt());
    }

    public Preview view(List<Goods> goods, Priced priced, Long userCouponId, List<CouponOption> options) {
        List<LineView> lines = new ArrayList<>();
        for (int i = 0; i < goods.size(); i++) {
            Goods g = goods.get(i);
            Priced.Line l = priced.lines().get(i);
            lines.add(new LineView(g.sku().getId(), g.product().getId(), g.product().getTitle(), g.sku().getSpecText(),
                    categories.art(g.product().getCategoryId()), g.sku().getColor(), g.sku().getPrice(), g.quantity(),
                    l.item().origin(), l.cuts(), l.pay()));
        }
        return new Preview(engines.current().version(), priced.origin(), priced.discount(), priced.pay(), userCouponId,
                lines, priced.steps(), options);
    }
}
