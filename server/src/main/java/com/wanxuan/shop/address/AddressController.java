package com.wanxuan.shop.address;

import com.wanxuan.shop.auth.Login;
import com.wanxuan.shop.common.R;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
public class AddressController {
    private final AddressService service;

    public record AddressReq(@NotBlank(message = "请填收货人") @Size(max = 20, message = "收货人最多 20 个字") String name,
                             @Pattern(regexp = "1[0-9]{10}", message = "手机号要 11 位数字") String phone,
                             @NotBlank(message = "请填地址") @Size(max = 100, message = "地址最多 100 个字") String detail, boolean isDefault) {
    }

    public record AddressView(long id, String name, String phone, String detail, boolean isDefault) {
    }

    @GetMapping
    public R<List<AddressView>> list() {
        return R.ok(service.list(Login.userId()).stream()
                .map(a -> new AddressView(a.getId(), a.getName(), a.getPhone(), a.getDetail(), a.getIsDefault())).toList());
    }

    @PostMapping
    public R<Long> add(@RequestBody @Valid AddressReq req) {
        return R.ok(save(null, req));
    }

    @PutMapping("/{id}")
    public R<Long> update(@PathVariable long id, @RequestBody @Valid AddressReq req) {
        return R.ok(save(id, req));
    }

    private long save(Long id, AddressReq req) {
        Address a = new Address();
        a.setId(id);
        a.setName(req.name().trim());
        a.setPhone(req.phone());
        a.setDetail(req.detail().trim());
        a.setIsDefault(req.isDefault());
        return service.save(Login.userId(), a);
    }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable long id) {
        service.remove(Login.userId(), id);
        return R.ok();
    }
}
