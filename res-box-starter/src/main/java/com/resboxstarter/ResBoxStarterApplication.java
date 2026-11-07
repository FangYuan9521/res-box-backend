package com.resboxstarter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com")
@MapperScan("com.**.mapper")
@EnableScheduling
@EnableConfigurationProperties
@EnableAsync
public class ResBoxStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResBoxStarterApplication.class, args);
    }

}
