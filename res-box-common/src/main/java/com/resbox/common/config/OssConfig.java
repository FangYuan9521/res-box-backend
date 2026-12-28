package com.resbox.common.config;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.credentials.CredentialsProvider;
import com.aliyun.sdk.service.oss2.credentials.StaticCredentialsProvider;

import com.resbox.common.component.OssProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;



@Component
@RequiredArgsConstructor
public class OssConfig {

    private final OssProperties ossProperties;

    @Bean
    private OSSClient init(){
        CredentialsProvider provider = new StaticCredentialsProvider(ossProperties.getAccessKeyId(), ossProperties.getAccessKeySecret());
        return OSSClient.newBuilder()
                .credentialsProvider(provider)
                .region(ossProperties.getRegion())
                .build();
    }

}
