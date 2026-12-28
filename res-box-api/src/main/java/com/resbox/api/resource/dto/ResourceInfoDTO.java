package com.resbox.api.resource.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ResourceInfoDTO {
    private String id;
    private String content;
    private MultipartFile file;
    // 0:文字 1:图片 2:链接
    private Integer type;
    private Integer level;
}
