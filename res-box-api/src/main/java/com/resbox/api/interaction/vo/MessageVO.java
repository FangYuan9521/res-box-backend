package com.resbox.api.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageVO {
    private String id;
    private String userId;
    private String content;
    private Integer isRead;
    private LocalDateTime createAt;
}
