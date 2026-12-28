package com.resbox.common.alarm.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Alarm {
    private String id;
    private String content;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
    private Integer status;
}
