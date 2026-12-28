package com.resbox.interaction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentLike {
    private String id;
    private String userId;
    private String commentId;
    private LocalDateTime createAt;
}
