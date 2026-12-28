package com.resbox.api.resource.vo;

import lombok.Data;

@Data
public class ResourceInfoVO {
    private String id;
    private String resId;
    private String content;
    // 0:文字 1:图片 2:链接
    private Integer type;
    // 内容排序
    private Integer level;
}
