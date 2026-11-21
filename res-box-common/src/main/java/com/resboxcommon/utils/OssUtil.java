package com.resboxcommon.utils;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.PresignOptions;
import com.aliyun.sdk.service.oss2.models.*;

import com.aliyun.sdk.service.oss2.transport.BinaryData;
import com.resboxcommon.exception.BusinessException;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * OSS SDK V2 工具类
 * 功能：上传MultipartFile文件、生成私有资源临时GET签名URL
 */
@Component
@RequiredArgsConstructor
public class OssUtil {

    private final OSSClient ossClient;
    private final OssProperties ossProperties;

    /**
     * 上传图片，返回oss文件key
     * @param file 上传文件
     * @return oss key
     */
    public String uploadFile(MultipartFile file) throws IOException {
        // 1. 获取原始文件名
        String originalFilename = file.getOriginalFilename();

        // 2. 验证文件名是否合法
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new BusinessException("文件名非法");
        }

        // 3. 获取文件后缀
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));

        // 4. 生成文件存储的目录，按天存储
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        // 5. 生成文件名，使用UUID
        String fileName = UUID.randomUUID() + suffix;

        // 6. 生成文件key
        String key = dateDir + "/" + fileName;

        // 7. 上传文件
        try {
            PutObjectRequest req = PutObjectRequest.newBuilder()
                    .bucket(ossProperties.getBucketName())
                    .key(key)
                    .body(BinaryData.fromStream(file.getInputStream(), file.getSize()))
                    .build();
            PutObjectResult result = ossClient.putObject(req);
        } catch (Exception e) {
            throw new BusinessException("上传文件失败:"+e.getMessage());
        }
        return key;
    }

    /**
     * 根据key生成临时预览URL
     * @param key oss文件key
     * @return 临时url
     */
    public String generatePresignedUrl(String key) {
        if (key == null || key.isBlank()) {
            throw new BusinessException("文件key为空");
        }
        HeadObjectRequest headReq = HeadObjectRequest.newBuilder()
                .bucket(ossProperties.getBucketName())
                .key(key)
                .build();
        try {
            ossClient.headObject(headReq);
        } catch (Exception e) {
            throw new BusinessException("文件不存在：" + key);
        }
        return presign(key);
    }

    /**
     * 只做本地预签名，不访问 OSS。列表场景使用，避免每条记录一次 headObject 造成 N+1。
     */
    public String presign(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        // 1. 创建GetObjectRequest对象
        GetObjectRequest getReq = GetObjectRequest.newBuilder()
                .bucket(ossProperties.getBucketName())
                .key(key)
                .build();

        // 2. 创建PresignOptions对象
        PresignOptions presignOptions = PresignOptions.newBuilder()
                .expiration(Duration.ofSeconds(ossProperties.getExpiration()))
                .build();

        // 3. 生成临时预签名URL
        PresignResult presign = ossClient.presign(getReq, presignOptions);
        return presign.url();
    }
}
