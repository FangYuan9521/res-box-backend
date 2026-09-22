package com.resboxstarter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com")
@MapperScan("com.**.mapper")
public class ResBoxStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResBoxStarterApplication.class, args);
    }

}
