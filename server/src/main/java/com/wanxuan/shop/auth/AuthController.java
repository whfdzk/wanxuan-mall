package com.wanxuan.shop.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.wanxuan.shop.common.BizException;
import com.wanxuan.shop.common.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserMapper users;
    private final TokenStore tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public record LoginReq(@NotBlank(message = "请填手机号") String phone,
                           @NotBlank(message = "请填密码") String password) {
    }

    public record RegisterReq(@Pattern(regexp = "1[0-9]{10}", message = "手机号要 11 位数字") String phone,
                              @Size(min = 6, max = 30, message = "密码 6 到 30 位") String password,
                              @NotBlank(message = "请填昵称") @Size(max = 20, message = "昵称最多 20 个字") String nickname) {
    }

    public record UserView(Long id, String phone, String nickname, String role) {
        static UserView of(User u) {
            return new UserView(u.getId(), u.getPhone(), u.getNickname(), u.getRole());
        }
    }

    public record LoginView(String token, UserView user) {
    }

    @PostMapping("/login")
    public R<LoginView> login(@RequestBody @Valid LoginReq req) {
        User user = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getPhone, req.phone()));
        // 不说到底是手机号没注册还是密码错，免得被人拿来试哪些手机号注册过
        if (user == null || !encoder.matches(req.password(), user.getPasswordHash())) {
            throw new BizException("手机号或密码不对");
        }
        return R.ok(new LoginView(tokens.create(user.getId(), user.getRole()), UserView.of(user)));
    }

    @PostMapping("/register")
    public R<LoginView> register(@RequestBody @Valid RegisterReq req) {
        User user = new User();
        user.setPhone(req.phone());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setNickname(req.nickname());
        user.setRole("USER");
        try {
            users.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BizException("这个手机号已经注册过了");
        }
        return R.ok(new LoginView(tokens.create(user.getId(), user.getRole()), UserView.of(user)));
    }

    @GetMapping("/me")
    public R<UserView> me() {
        return R.ok(UserView.of(users.selectById(Login.userId())));
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        tokens.remove(AuthInterceptor.tokenOf(request));
        return R.ok();
    }
}
