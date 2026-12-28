package com.resbox.resource.entity;

import lombok.Data;

@Data
public class ResourceInfo {
    private String id;
    private String resId;
    private String content;
    // 0:文字 1:图片 2:链接
    private Integer type;
    private Integer level;
}
