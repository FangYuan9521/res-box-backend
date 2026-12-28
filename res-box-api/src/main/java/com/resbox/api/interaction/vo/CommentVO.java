package com.resbox.api.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class CommentVO {
    private String id;
    private String userId;
    private String userNickname;
    private String resId;
    // 父评论 id（楼中楼）
    private String parentId;
    // 子回复（楼中楼列表）
    private List<CommentVO> children = new ArrayList<>();
    // 回复时展示的“回复 @xxx”
    private String replyToNickname;
    private String content;
    private LocalDateTime createAt;
    // 0删除，1正常
    private Integer status;
    // 0未置顶，1置顶
    private Integer isTop;
    // 点赞数
    private Integer likeCount;
    // 当前登录用户是否已点赞
    private Boolean liked;
}
