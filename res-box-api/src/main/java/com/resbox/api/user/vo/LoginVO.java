package com.resbox.api.user.vo;

import lombok.Data;

/**
 * 登录/刷新返回的双 token。
 * accessToken 是短期 JWT（带 userId、roleId），refreshToken 是长期 UUID，只存 Redis。
 */
@Data
public class LoginVO {
    private String accessToken;
    private String refreshToken;
    // accessToken 有效秒数
    private Long expiresIn;
    // refreshToken 有效秒数（滑动过期，每次刷新重新计时）
    private Long refreshExpiresIn;
}
