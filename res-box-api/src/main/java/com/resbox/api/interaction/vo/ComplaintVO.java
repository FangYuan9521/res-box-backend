package com.resbox.api.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ComplaintVO {
    private String id;
    private String userId;
    private String targetId;
    // 1:用户 2:资源 3:评论
    private Integer type;
    private LocalDateTime createAt;
    // 0待处理，1已处理，2驳回
    private Integer status;
}
