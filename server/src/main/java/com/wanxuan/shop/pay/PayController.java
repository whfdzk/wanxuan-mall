package com.wanxuan.shop.pay;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pay")
@RequiredArgsConstructor
public class PayController {
    private final PayService service;
    private final PaySigner signer;

    public record CreateReq(long orderId) {
    }

    public record CallbackReq(String payNo, String channelNo, int amount, String sign) {
    }

    @PostMapping("/create")
    public R<PayService.PayView> create(@RequestBody CreateReq req) {
        return R.ok(service.create(Login.userId(), req.orderId()));
    }

    /**
     * 模拟渠道：假装用户在支付软件里点了确认，然后像真渠道一样签好名回调我们。
     * 换成真渠道时删掉这个接口，把签名校验换成渠道给的那一套，别的都不用动。
     */
    @PostMapping("/mock/{payNo}/confirm")
    public R<PayService.PayResult> confirm(@PathVariable String payNo) {
        Payment p = service.find(payNo);
        if (p == null || p.getUserId() != Login.userId()) throw new BizException("没有这张支付单");
        String channelNo = "MOCK" + payNo;
        return R.ok(service.callback(payNo, channelNo, p.getAmount(), signer.sign(payNo, channelNo, p.getAmount())));
    }

    @PostMapping("/callback")
    public R<PayService.PayResult> callback(@RequestBody CallbackReq req) {
        return R.ok(service.callback(req.payNo(), req.channelNo(), req.amount(), req.sign()));
    }
}
