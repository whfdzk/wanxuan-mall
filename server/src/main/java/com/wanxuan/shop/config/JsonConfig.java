package com.wanxuan.shop.config;

import com.wanxuan.shop.common.Times;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ext.javatime.deser.LocalDateTimeDeserializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.time.LocalDateTime;

/** 时间统一成 2026-01-05 08:30:00 这种样子，前端不用再处理中间那个 T */
@Configuration
public class JsonConfig {
    @Bean
    JsonMapperBuilderCustomizer timeFormat() {
        SimpleModule module = new SimpleModule("time");
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(Times.DATE_TIME));
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(Times.DATE_TIME));
        // 前端没传的数字、开关当成 0 和 false，不要整个请求都报错
        return builder -> builder.addModule(module).disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);
    }
}
