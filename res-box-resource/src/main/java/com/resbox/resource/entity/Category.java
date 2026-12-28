package com.resbox.resource.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Category {
    private String id;
    private String categoryName;
    private LocalDateTime createAt;
    // 0禁用，1正常
    private Integer status;
}
