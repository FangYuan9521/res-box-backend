package com.resbox.user.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private String id;
    private String username;
    private String password;
    private String nickname;
    private String roleId;
    private LocalDateTime createAt;
    // 0:禁用 1:正常
    private Integer status;
}
