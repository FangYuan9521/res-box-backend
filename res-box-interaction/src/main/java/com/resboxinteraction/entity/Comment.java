package com.resboxinteraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Comment {
    private String id;
    private String userId;
    private String resId;
    private String content;
    private LocalDateTime createAt;
    // 0删除，1正常
    private Integer status;
}
