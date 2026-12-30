package com.wanxuan.shop.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.coupon.Coupon;
import com.wanxuan.shop.coupon.CouponMapper;
import com.wanxuan.shop.coupon.UserCoupon;
import com.wanxuan.shop.coupon.UserCouponMapper;
import com.wanxuan.shop.price.Offer;
import com.wanxuan.shop.price.OfferParser;
import com.wanxuan.shop.price.Priced;
import com.wanxuan.shop.price.PriceService;
import com.wanxuan.shop.price.Promotion;
import com.wanxuan.shop.price.PromotionMapper;
import com.wanxuan.shop.price.Promotions;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 活动和优惠券。规则填错了会直接少收钱，所以存之前多查几遍，还能先试算 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class OfferAdminController {
    private final PromotionMapper promotions;
    private final Promotions active;
    private final CouponMapper coupons;
    private final UserCouponMapper userCoupons;
    private final OfferParser parser;
    private final PriceService prices;
    private final JsonMapper json;

    public record PromotionView(long id, String name, String type, String scopeType, List<Long> scopeIds, String scopeText, JsonNode rule,
                                LocalDateTime startAt, LocalDateTime endAt, String status, String text) {
    }

    public record PromotionReq(String name, String type, String scopeType, List<Long> scopeIds, JsonNode rule, LocalDateTime startAt, LocalDateTime endAt) {
    }

    public record CouponView(long id, String name, String type, int threshold, int cut, int rate, int maxCut, String scopeType, List<Long> scopeIds,
                             String scopeText, int total, int claimed, long used, int perUser, LocalDateTime startAt, LocalDateTime endAt, String status, String text) {
    }

    public record CouponReq(String name, String type, int threshold, int cut, int rate, int maxCut, String scopeType, List<Long> scopeIds, int total,
                            int perUser, LocalDateTime startAt, LocalDateTime endAt) {
    }

    public record StatusReq(String status) {
    }

    public record TryReq(List<PriceService.Want> items, Long couponId) {
    }

    // ---------- 活动 ----------

    @GetMapping("/promotions")
    public R<List<PromotionView>> promotions() {
        return R.ok(promotions.selectList(Wrappers.<Promotion>lambdaQuery().orderByDesc(Promotion::getId)).stream()
                .map(p -> new PromotionView(p.getId(), p.getName(), p.getType(), p.getScopeType(), Csv.ids(p.getScopeIds()),
                        parser.scopeText(p.getScopeType(), p.getScopeIds()), json.readTree(p.getRule()), p.getStartAt(), p.getEndAt(), p.getStatus(),
                        parser.text(parser.of(p)))).toList());
    }

    @PostMapping("/promotions")
    public R<Long> addPromotion(@RequestBody PromotionReq req) {
        return R.ok(savePromotion(new Promotion(), req));
    }

    @PutMapping("/promotions/{id}")
    public R<Long> updatePromotion(@PathVariable long id, @RequestBody PromotionReq req) {
        Promotion p = promotions.selectById(id);
        if (p == null) throw new BizException("没有这个活动");
        return R.ok(savePromotion(p, req));
    }

    private long savePromotion(Promotion p, PromotionReq req) {
        common(req.name(), req.scopeType(), req.scopeIds(), req.startAt(), req.endAt());
        ProductAdminService.need("DISCOUNT".equals(req.type()) || "FULL_CUT".equals(req.type()), "活动类型不对");
        ProductAdminService.need(req.rule() != null, "请填规则");
        p.setName(req.name().trim());
        p.setType(req.type());
        p.setScopeType(req.scopeType());
        p.setScopeIds(Csv.join(req.scopeIds()));
        p.setRule(req.rule().toString());
        p.setStartAt(req.startAt());
        p.setEndAt(req.endAt());
        if (p.getStatus() == null) p.setStatus("ON");
        checkRule(p);
        promotions.insertOrUpdate(p);
        active.forget();
        return p.getId();
    }

    /** 能不能按算价时的样子读出来，读出来的数合不合理 */
    private void checkRule(Promotion p) {
        Offer offer;
        try {
            offer = parser.of(p);
        } catch (Exception e) {
            throw new BizException("规则的格式不对");
        }
        if (offer instanceof Offer.Discount d) ProductAdminService.need(d.rate() >= 10 && d.rate() < 100, "折扣要在 1 折到 9.9 折之间");
        if (offer instanceof Offer.FullCut f) {
            ProductAdminService.need(!f.tiers().isEmpty() && f.tiers().size() <= 5, "满减要有 1 到 5 档");
            for (Offer.Tier t : f.tiers()) ProductAdminService.need(t.full() > 0 && t.cut() > 0 && t.cut() < t.full(), "减的钱要比门槛少");
        }
    }

    @PutMapping("/promotions/{id}/status")
    public R<Void> promotionStatus(@PathVariable long id, @RequestBody StatusReq req) {
        promotions.update(Wrappers.<Promotion>lambdaUpdate().eq(Promotion::getId, id).set(Promotion::getStatus, status(req)));
        active.forget();
        return R.ok();
    }

    // ---------- 优惠券 ----------

    @GetMapping("/coupons")
    public R<List<CouponView>> coupons() {
        Map<Long, Long> used = userCoupons.selectList(Wrappers.<UserCoupon>lambdaQuery().select(UserCoupon::getCouponId)
                .eq(UserCoupon::getStatus, "USED")).stream().collect(Collectors.groupingBy(UserCoupon::getCouponId, Collectors.counting()));
        return R.ok(coupons.selectList(Wrappers.<Coupon>lambdaQuery().orderByDesc(Coupon::getId)).stream()
                .map(c -> new CouponView(c.getId(), c.getName(), c.getType(), c.getThreshold(), c.getCut(), c.getRate(), c.getMaxCut(), c.getScopeType(),
                        Csv.ids(c.getScopeIds()), parser.scopeText(c.getScopeType(), c.getScopeIds()), c.getTotal(), c.getClaimed(), used.getOrDefault(c.getId(), 0L),
                        c.getPerUser(), c.getStartAt(), c.getEndAt(), c.getStatus(), parser.text(parser.of(c)))).toList());
    }

    @PostMapping("/coupons")
    public R<Long> addCoupon(@RequestBody CouponReq req) {
        common(req.name(), req.scopeType(), req.scopeIds(), req.startAt(), req.endAt());
        boolean cut = "CUT".equals(req.type());
        ProductAdminService.need(cut || "RATE".equals(req.type()), "券的类型不对");
        ProductAdminService.need(req.threshold() >= 0 && req.maxCut() >= 0, "门槛和封顶不能是负数");
        ProductAdminService.need(!cut || req.cut() > 0 && (req.threshold() == 0 || req.cut() < req.threshold()), "减的钱要大于 0，并且比门槛少");
        ProductAdminService.need(cut || req.rate() >= 10 && req.rate() < 100, "折扣要在 1 折到 9.9 折之间");
        ProductAdminService.need(req.total() >= 1 && req.perUser() >= 1 && req.perUser() <= 10, "张数至少 1 张，每人限领 1 到 10 张");
        Coupon c = new Coupon();
        c.setName(req.name().trim());
        c.setType(req.type());
        c.setThreshold(req.threshold());
        c.setCut(cut ? req.cut() : 0);
        c.setRate(cut ? 100 : req.rate());
        c.setMaxCut(cut ? 0 : req.maxCut());
        c.setScopeType(req.scopeType());
        c.setScopeIds(Csv.join(req.scopeIds()));
        c.setTotal(req.total());
        c.setClaimed(0);
        c.setPerUser(req.perUser());
        c.setStartAt(req.startAt());
        c.setEndAt(req.endAt());
        c.setStatus("ON");
        coupons.insert(c);
        return R.ok(c.getId());
    }

    /** 已经发到别人手里的券，说好的优惠不能变，只让改名字、总数和结束时间 */
    @PutMapping("/coupons/{id}")
    public R<Void> updateCoupon(@PathVariable long id, @RequestBody CouponReq req) {
        Coupon c = coupons.selectById(id);
        if (c == null) throw new BizException("没有这张券");
        ProductAdminService.need(req.name() != null && !req.name().isBlank() && req.name().length() <= 30, "名字 1 到 30 个字");
        ProductAdminService.need(req.total() >= c.getClaimed(), "已经领走 " + c.getClaimed() + " 张，总数不能更少");
        ProductAdminService.need(req.endAt() != null && req.endAt().isAfter(c.getStartAt()), "结束时间要比开始时间晚");
        ProductAdminService.need(c.canEndAt(req.endAt()), "已经有人领了，结束时间只能往后延");
        // 只写这三列。整行写回去会把这期间别人领走的数量盖掉
        coupons.update(Wrappers.<Coupon>lambdaUpdate().eq(Coupon::getId, id).set(Coupon::getName, req.name().trim())
                .set(Coupon::getTotal, req.total()).set(Coupon::getEndAt, req.endAt()));
        return R.ok();
    }

    @PutMapping("/coupons/{id}/status")
    public R<Void> couponStatus(@PathVariable long id, @RequestBody StatusReq req) {
        coupons.update(Wrappers.<Coupon>lambdaUpdate().eq(Coupon::getId, id).set(Coupon::getStatus, status(req)));
        return R.ok();
    }

    /** 试算：不下单，先看看按现在的活动会怎么算 */
    @PostMapping("/price/try")
    public R<PriceService.Preview> tryPrice(@RequestBody TryReq req) {
        List<PriceService.Goods> goods = prices.load(req.items());
        Coupon c = req.couponId() == null ? null : coupons.selectById(req.couponId());
        Priced priced = prices.calculate(goods, c == null ? null : parser.of(c));
        return R.ok(prices.view(goods, priced, null, List.of()));
    }

    private String status(StatusReq req) {
        ProductAdminService.need("ON".equals(req.status()) || "OFF".equals(req.status()), "状态不对");
        return req.status();
    }

    private void common(String name, String scopeType, List<Long> ids, LocalDateTime start, LocalDateTime end) {
        ProductAdminService.need(name != null && !name.isBlank() && name.length() <= 30, "名字 1 到 30 个字");
        ProductAdminService.need(List.of("ALL", "CATEGORY", "PRODUCT").contains(String.valueOf(scopeType)), "请选适用范围");
        ProductAdminService.need("ALL".equals(scopeType) || ids != null && !ids.isEmpty() && ids.size() <= 50, "请选适用的类目或商品，最多 50 个");
        ProductAdminService.need(start != null && end != null && start.isBefore(end), "结束时间要比开始时间晚");
    }
}
