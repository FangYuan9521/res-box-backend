package com.resbox.api.dto;

import lombok.Data;

@Data
public class MessageDTO {
    private String id;
    private String targetId;
    private String userId;
    private String content;
    private Integer type;
}
