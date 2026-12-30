package com.wanxuan.shop.coupon;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CouponController {
    private final CouponService service;

    @GetMapping("/api/coupons")
    public R<List<CouponView>> list() {
        return R.ok(service.claimable(Login.userId()));
    }

    @PostMapping("/api/coupons/{id}/claim")
    public R<Void> claim(@PathVariable long id) {
        service.claim(Login.userId(), id);
        return R.ok();
    }

    @GetMapping("/api/my-coupons")
    public R<List<CouponView>> mine(@RequestParam(required = false) String status) {
        return R.ok(service.mine(Login.userId(), status));
    }
}
