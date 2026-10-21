package com.resboxaudit.entity;

import lombok.Data;

@Data
public class SafeWord {
    private String id;
    private String wordMd5;
    private Integer status;
}
