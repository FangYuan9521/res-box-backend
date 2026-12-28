package com.resbox.starter.config;


import com.resbox.starter.interceptor.AllInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class MVCConfig implements WebMvcConfigurer {

    private final AllInterceptor allInterceptor;
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("添加拦截器");
        registry.addInterceptor(allInterceptor)
                .addPathPatterns("/**");
    }
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5174","http://localhost:5173","http://localhost:80","https://resbox.unyieldinglwj.top","https://resboxadmin.unyieldinglwj.top")
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
