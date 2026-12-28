package com.resbox.api.resource.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CategoryDTO {
    private String id;
    private String categoryName;
    private LocalDateTime createAt;
    // 0禁用，1正常
    private Integer status;
}
