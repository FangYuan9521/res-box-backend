package com.resbox.audit.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiReview {
    private String id;
    private String targetId;
    // 1:用户 2:资源 3:评论
    private Integer type;
    // 0:异常 1:正常
    private Integer aiRes;
    private String content;
    private LocalDateTime createAt;
}
