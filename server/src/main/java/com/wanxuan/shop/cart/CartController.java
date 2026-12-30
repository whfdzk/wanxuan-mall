package com.wanxuan.shop.cart;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.Csv;
import com.wanxuan.shop.common.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService service;

    public record AddReq(long skuId, int quantity) {
    }

    public record UpdateReq(Integer quantity, Boolean checked) {
    }

    @GetMapping
    public R<List<CartService.View>> list() {
        return R.ok(service.list(Login.userId()));
    }

    @PostMapping
    public R<Void> add(@RequestBody AddReq req) {
        service.add(Login.userId(), req.skuId(), req.quantity());
        return R.ok();
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable long id, @RequestBody UpdateReq req) {
        service.update(Login.userId(), id, req.quantity(), req.checked());
        return R.ok();
    }

    @PutMapping("/check-all")
    public R<Void> checkAll(@RequestBody UpdateReq req) {
        service.checkAll(Login.userId(), Boolean.TRUE.equals(req.checked()));
        return R.ok();
    }

    @DeleteMapping
    public R<Void> remove(@RequestParam String ids) {
        service.remove(Login.userId(), Csv.ids(ids));
        return R.ok();
    }
}
