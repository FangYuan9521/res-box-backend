package com.resbox.starter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.resbox")
@MapperScan("com.resbox.**.mapper")
@EnableScheduling
@EnableConfigurationProperties
@EnableAsync
public class ResBoxStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResBoxStarterApplication.class, args);
    }

}
