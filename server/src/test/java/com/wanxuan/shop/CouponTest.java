package com.wanxuan.shop;

import com.wanxuan.shop.coupon.Coupon;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** 券发出去以后还能改什么，不需要数据库 */
class CouponTest {
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 31, 0, 0);

    private static Coupon claimed(int n) {
        Coupon c = new Coupon();
        c.setClaimed(n);
        c.setEndAt(END);
        return c;
    }

    @Test
    void 有人领走以后_结束时间只能往后延() {
        assertThat(claimed(1).canEndAt(END.minusSeconds(1))).isFalse();
        assertThat(claimed(1).canEndAt(END)).isTrue();
        assertThat(claimed(1).canEndAt(END.plusDays(7))).isTrue();
        // 一张都没领走，谁也没拿到手，想怎么改都行
        assertThat(claimed(0).canEndAt(END.minusDays(7))).isTrue();
    }
}
