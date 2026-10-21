package com.resboxuser.entity;

import lombok.Data;

@Data
public class RolePermission {
    private String id;
    private String roleId;
    private String permissionId;
}
