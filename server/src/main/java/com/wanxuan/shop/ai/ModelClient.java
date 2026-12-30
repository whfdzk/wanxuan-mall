package com.wanxuan.shop.ai;

import com.wanxuan.shop.config.AppProps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/**
 * 调大模型。用的是各家都支持的 /chat/completions 格式，换模型只要改地址、名字和密钥。
 * 没填密钥时 available() 是 false，调用的地方会改走本地规则，这就是界面上的“演示模式”。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelClient {
    private final AppProps props;
    private volatile RestClient client;

    public boolean available() {
        String key = props.getAi().getApiKey();
        return key != null && !key.isBlank();
    }

    public String mode() {
        return available() ? "real" : "demo";
    }

    public String modelName() {
        return available() ? props.getAi().getModel() : "本地规则";
    }

    /** 失败返回 null，由调用的地方退回本地规则，模型挂了不能影响买东西 */
    public String chat(String system, String user) {
        if (!available()) return null;
        try {
            JsonNode body = client().post().uri("/chat/completions").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("model", props.getAi().getModel(), "temperature", 0,
                            "messages", List.of(Map.of("role", "system", "content", system),
                                    Map.of("role", "user", "content", user))))
                    .retrieve().body(JsonNode.class);
            return body.at("/choices/0/message/content").asString();
        } catch (Exception e) {
            log.warn("模型调用失败，改用本地规则：{}", e.getMessage());
            return null;
        }
    }

    private RestClient client() {
        if (client == null) {
            var factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(5000);
            factory.setReadTimeout(30000);
            client = RestClient.builder().requestFactory(factory).baseUrl(props.getAi().getBaseUrl())
                    .defaultHeader("Authorization", "Bearer " + props.getAi().getApiKey()).build();
        }
        return client;
    }
}
