package com.resbox.interaction.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class History {
    private String id;
    private String userId;
    private String resId;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
}
