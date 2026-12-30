package com.wanxuan.shop.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传目录的静态访问映射：磁盘上的 upload/ 目录，通过 /files/** 读出来。
 * 只放开这一个目录，不把整个磁盘暴露出去。放在 /api 之外，所以不经过登录拦截器。
 */
@Configuration
public class FileResourceConfig implements WebMvcConfigurer {

    @Value("${app.upload-dir:upload}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = dir.toUri().toString();
        if (!location.endsWith("/")) location = location + "/";
        registry.addResourceHandler("/files/**").addResourceLocations(location);
    }
}
