package com.resbox.api.dto;

import lombok.Data;

@Data
public class ReviewMessageDTO {
    private String id;
    private String targetId;
    private String userId;
    private String content;
    // 1 用户昵称，2 资源，3 评论
    private Integer type;
}
