package com.wanxuan.shop.price;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PriceController {
    private final PriceService service;

    public record PreviewReq(List<PriceService.Want> items, Long userCouponId, boolean autoCoupon) {
    }

    @PostMapping("/api/price/preview")
    public R<PriceService.Preview> preview(@RequestBody PreviewReq req) {
        return R.ok(service.preview(Login.userId(), req.items(), req.userCouponId(), req.autoCoupon()));
    }
}
