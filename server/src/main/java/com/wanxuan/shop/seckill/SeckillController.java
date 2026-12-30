package com.wanxuan.shop.seckill;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.R;
import com.wanxuan.shop.common.Times;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {
    private final SeckillService service;

    public record ListView(LocalDateTime now, List<SeckillService.EventView> events) {
    }

    public record BuyReq(@NotBlank(message = "缺少 requestId") @Size(max = 40, message = "requestId 太长") String requestId, long addressId) {
    }

    @GetMapping
    public R<ListView> list() {
        return R.ok(new ListView(Times.now(), service.list(Login.userIdOrNull())));
    }

    @PostMapping("/items/{id}/buy")
    public R<SeckillResult> buy(@PathVariable long id, @RequestBody @Valid BuyReq req) {
        long userId = Login.userId();
        return R.ok(service.buy(new BuyCmd(id, userId, req.requestId(), req.addressId())));
    }

    @GetMapping("/result/{token}")
    public R<SeckillResult> result(@PathVariable String token) {
        return R.ok(service.result(Login.userId(), token));
    }
}
