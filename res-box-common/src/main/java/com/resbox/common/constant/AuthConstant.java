package com.resbox.common.constant;

/**
 * 鉴权相关常量。前端只认 code=40101 触发无感刷新，其余 401 一律按未登录/限流处理。
 */
public class AuthConstant {
    /** 短 token 过期：HTTP 401 + 此 code，前端拿 refreshToken 换新 accessToken */
    public static final Integer TOKEN_EXPIRED_CODE = 40101;
    public static final String TOKEN_EXPIRED_MSG = "登录已过期";

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String REFRESH_TOKEN_HEADER = "X-Refresh-Token";

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_ROLE_ID = "roleId";
}
