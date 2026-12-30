package com.wanxuan.shop;

import com.wanxuan.shop.auth.TokenStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** 普通用户换着写法敲管理端的门，一扇都不能开。用真的 HTTP 请求，因为问题就出在网址怎么解析上 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.redis-prefix=sp-test-door:")
@ActiveProfiles("test")
@DirtiesContext
class AdminDoorTest {
    @Autowired Environment env;
    @Autowired TokenStore tokens;

    private String call(String path, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + env.getProperty("local.server.port") + path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/admin/versions", "/api/%61dmin/versions", "/api/admin;x=1/versions", "/api;x=1/admin/versions", "/api/adm%69n/coupons",
            "/api/bench/counters", "/api/%62ench/counters", "/api/bench;x=1/counters"})
    void 普通用户换什么写法都进不去(String path) throws Exception {
        String token = tokens.create(1, "USER");
        assertThat(call(path, token)).doesNotContain("\"code\":0");
        assertThat(call(path, null)).doesNotContain("\"code\":0");
        tokens.remove(token);
    }

    @Test
    void 管理员和游客该能用的照样能用() throws Exception {
        String token = tokens.create(9, "ADMIN");
        assertThat(call("/api/admin/versions", token)).contains("\"code\":0");
        assertThat(call("/api/home", null)).contains("\"code\":0");
        assertThat(call("/api/products/1/reviews", null)).contains("\"code\":0");
        assertThat(call("/api/orders", null)).contains("401");
        tokens.remove(token);
    }
}
