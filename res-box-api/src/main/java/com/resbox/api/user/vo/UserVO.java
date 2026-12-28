package com.resbox.api.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {
    private String id;
    private String username;
    private String nickname;
    private String roleName;
    private String roleId;
    private LocalDateTime createAt;
    private Integer status;
}
