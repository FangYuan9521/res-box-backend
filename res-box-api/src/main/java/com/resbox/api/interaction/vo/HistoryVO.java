package com.resbox.api.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoryVO {
    private String id;
    private String userId;
    private String resId;
    private LocalDateTime createAt;
}
