package com.resbox.resource.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Resource {
    private String id;
    private String title;
    private String categoryId;
    private String avatar;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
    // 0:禁用 1:正常
    private Integer status;
    private Integer star;
    private Integer pageView;
}
