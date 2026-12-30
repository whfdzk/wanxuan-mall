package com.wanxuan.shop;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.ApplicationPidFileWriter;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
@MapperScan(basePackages = "com.wanxuan.shop", annotationClass = Mapper.class)
public class ShopApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ShopApplication.class);
        // 启动脚本会指定一个文件，让程序把自己的进程号写进去，停止脚本照着它来关，不会关错
        if (System.getProperty("spring.pid.file") != null) app.addListeners(new ApplicationPidFileWriter());
        app.run(args);
    }
}
