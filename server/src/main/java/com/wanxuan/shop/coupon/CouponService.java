package com.wanxuan.shop.coupon;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.Times;
import com.wanxuan.shop.price.Offer;
import com.wanxuan.shop.price.OfferParser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CouponService {
    private final CouponMapper coupons;
    private final UserCouponMapper userCoupons;
    private final OfferParser parser;

    /** 手里的一张券，算价时要用 */
    public record Held(long userCouponId, Coupon coupon, Offer.Coupon offer) {
    }

    private List<Coupon> open() {
        return coupons.selectList(Wrappers.<Coupon>lambdaQuery().eq(Coupon::getStatus, "ON")
                .le(Coupon::getStartAt, Times.now()).gt(Coupon::getEndAt, Times.now()).orderByAsc(Coupon::getId));
    }

    /** userId 为空表示没登录 */
    public List<CouponView> claimable(Long userId) {
        Map<Long, Long> mine = userId == null ? Map.of() : userCoupons.selectList(
                        Wrappers.<UserCoupon>lambdaQuery().eq(UserCoupon::getUserId, userId)).stream()
                .collect(Collectors.groupingBy(UserCoupon::getCouponId, Collectors.counting()));
        return open().stream().map(c -> {
            int got = mine.getOrDefault(c.getId(), 0L).intValue();
            boolean can = got < c.getPerUser() && c.getClaimed() < c.getTotal();
            return view(c, null, can, got, c.getStatus());
        }).toList();
    }

    /** 某件商品能用的券，商品页上显示 */
    public List<CouponView> forProduct(Long userId, long productId, long categoryId) {
        Map<Long, Coupon> open = open().stream().collect(Collectors.toMap(Coupon::getId, c -> c));
        return claimable(userId).stream().filter(v -> parser.of(open.get(v.id())).scope().covers(productId, categoryId)).toList();
    }

    @Transactional
    public void claim(long userId, long couponId) {
        Coupon c = coupons.selectById(couponId);
        if (c == null || c.getStartAt().isAfter(Times.now()) || !c.getEndAt().isAfter(Times.now())) throw new BizException("这张券领不了了");
        int got = Math.toIntExact(userCoupons.selectCount(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getCouponId, couponId)));
        if (got >= c.getPerUser()) throw new BizException("每人限领 " + c.getPerUser() + " 张，你已经领过了");
        UserCoupon uc = new UserCoupon();
        uc.setCouponId(couponId);
        uc.setUserId(userId);
        uc.setSeq(got + 1);
        uc.setStatus("UNUSED");
        try {
            userCoupons.insert(uc);
        } catch (DuplicateKeyException e) {
            // 连点两下，两个请求都看到“还没领过”，第几张一样，被唯一索引挡住一个
            throw new BizException("点得太快了，已经领到一张");
        }
        if (coupons.takeOne(couponId) == 0) throw new BizException("券领完了");
    }

    public List<CouponView> mine(long userId, String status) {
        boolean expired = "EXPIRED".equals(status);
        List<UserCoupon> list = userCoupons.selectList(Wrappers.<UserCoupon>lambdaQuery().eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, "USED".equals(status) ? "USED" : "UNUSED").orderByDesc(UserCoupon::getId));
        Map<Long, Coupon> byId = byId(list);
        return list.stream().filter(u -> "USED".equals(status) || byId.get(u.getCouponId()).getEndAt().isAfter(Times.now()) != expired)
                .map(u -> view(byId.get(u.getCouponId()), u.getId(), false, 1, status == null ? "UNUSED" : status)).toList();
    }

    private Map<Long, Coupon> byId(List<UserCoupon> list) {
        if (list.isEmpty()) return Map.of();
        return coupons.selectByIds(list.stream().map(UserCoupon::getCouponId).distinct().toList()).stream()
                .collect(Collectors.toMap(Coupon::getId, c -> c));
    }

    /** 这个人手里没用过、没过期的券，快过期的排前面 */
    public List<Held> held(long userId) {
        List<UserCoupon> list = userCoupons.selectList(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getStatus, "UNUSED"));
        Map<Long, Coupon> byId = byId(list);
        return list.stream().map(u -> new Held(u.getId(), byId.get(u.getCouponId()), parser.of(byId.get(u.getCouponId()))))
                .filter(h -> h.coupon().getEndAt().isAfter(Times.now()) && !h.coupon().getStartAt().isAfter(Times.now()))
                .sorted(Comparator.comparing(h -> h.coupon().getEndAt())).toList();
    }

    public String nameOf(Long userCouponId) {
        if (userCouponId == null) return null;
        UserCoupon u = userCoupons.selectById(userCouponId);
        return u == null ? null : coupons.selectById(u.getCouponId()).getName();
    }

    private CouponView view(Coupon c, Long userCouponId, boolean canClaim, int mine, String status) {
        return new CouponView(c.getId(), userCouponId, c.getName(), parser.text(parser.of(c)),
                parser.scopeText(c.getScopeType(), c.getScopeIds()), c.getTotal(), c.getClaimed(), canClaim, mine,
                c.getStartAt(), c.getEndAt(), status);
    }
}
