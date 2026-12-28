package com.resbox.interaction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Collect {
    private String id;
    private String userId;
    private String resId;
    // 0:取消收藏 1:收藏
    private Integer status;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
}
