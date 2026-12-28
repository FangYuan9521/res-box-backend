package com.resbox.interaction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Comment {
    private String id;
    private String userId;
    private String resId;
    // 父评论 id，为空表示主评论；子评论即楼中楼回复
    private String parentId;
    private String content;
    private LocalDateTime createAt;
    // 0删除，1正常
    private Integer status;
    // 0未置顶，1置顶（仅主评论可置顶）
    private Integer isTop;
    // 点赞数
    private Integer likeCount;
}
