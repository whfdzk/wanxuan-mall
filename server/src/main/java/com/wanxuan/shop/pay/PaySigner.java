package com.wanxuan.shop.pay;

import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/** 回调是个公开的地址，谁都能访问。靠签名确认消息真是渠道发的，金额也没被改过 */
@Component
@RequiredArgsConstructor
public class PaySigner {
    private final AppProps props;

    public String sign(String payNo, String channelNo, int amount) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(props.getPay().getSignKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String text = payNo + "|" + channelNo + "|" + amount;
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("签名算法不可用", e);
        }
    }

    boolean matches(String payNo, String channelNo, int amount, String sign) {
        // 用固定时间的比较，避免别人靠响应快慢一位一位猜出签名
        return sign != null && MessageDigest.isEqual(sign(payNo, channelNo, amount).getBytes(StandardCharsets.UTF_8),
                sign.getBytes(StandardCharsets.UTF_8));
    }
}
