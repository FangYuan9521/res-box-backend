package com.resbox.interaction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Message {
    private String id;
    private String userId;
    private String content;
    private Integer isRead;
    private LocalDateTime createAt;
}
