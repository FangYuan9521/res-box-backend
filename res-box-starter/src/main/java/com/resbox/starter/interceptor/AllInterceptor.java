package com.resbox.starter.interceptor;

import com.resbox.common.face.NeedAdmin;
import com.resbox.common.face.NeedUser;
import com.resbox.common.service.AuthTokenService;
import com.resbox.common.utils.JwtUtil;
import com.resbox.common.utils.RedisUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

import static com.resbox.common.constant.AuthConstant.*;
import static com.resbox.common.constant.RedisConstant.*;


@Slf4j
@Component
@RequiredArgsConstructor
public class AllInterceptor implements HandlerInterceptor {
    private final StringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;
    private final AuthTokenService authTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 获取ip
        String ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        request.setAttribute("ip", ip);

        // IP 限流：语义是 429，不是未登录 401（前端不会因此清 token）
        if (!RedisUtil.slideWindowLimitBan(IP_WINDOW_KEY + ip, IP_BAN_KEY + ip, IP_VIOLATE_KEY + ip)) {
            return write429(response, "请求过于频繁，请稍后再试");
        }

        log.info("{} {} ip: {}", request.getMethod(), request.getRequestURI(), ip);
        redisTemplate.opsForSet().add(TODAY_IPS_KEY, ip);

        // 2. 不是Controller方法，直接放行（静态资源等）
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        redisTemplate.opsForValue().increment(TODAY_VISIT_KEY);

        // 3. 方法上的注解
        boolean needAdmin = handlerMethod.hasMethodAnnotation(NeedAdmin.class);
        boolean needUser = handlerMethod.hasMethodAnnotation(NeedUser.class);

        // 4. 解析短 token（JWT）：有效且角色版本一致才把 userId/roleId 放进请求属性
        String token = request.getHeader(AUTHORIZATION_HEADER);
        JwtUtil.ParseResult parsed = jwtUtil.parse(token);
        String roleId = null;
        boolean versionMatched = false;
        if (parsed.status() == JwtUtil.Status.VALID) {
            JwtUtil.Claims claims = parsed.claims();
            long currentVersion = authTokenService.currentRoleVersion(claims.userId());
            if (claims.version() == currentVersion) {
                versionMatched = true;
                request.setAttribute(ATTR_USER_ID, claims.userId());
                request.setAttribute(ATTR_ROLE_ID, claims.roleId());
                roleId = claims.roleId();

                // 用户维度限流
                if (!RedisUtil.slideWindowLimitBan(USER_WINDOW_KEY + claims.userId(), USER_BAN_KEY + claims.userId(), USER_VIOLATE_KEY + claims.userId())) {
                    return write429(response, "请求过于频繁，请稍后再试");
                }
            } else {
                log.info("角色版本已变更，旧短 token 失效，userId:{} tokenVer:{} currentVer:{}",
                        claims.userId(), claims.version(), currentVersion);
            }
        }

        // 5. 不需要鉴权，直接放行（过期 token / 角色版本过期都不拦公开接口）
        if (!needAdmin && !needUser) {
            return true;
        }

        // 6. 需要鉴权：未带 token
        if (token == null || token.isBlank()) {
            log.warn("没有token");
            return write401(response, "无权限", 401);
        }

        // 7. 短 token 过期：返回 40101，前端用长 token 无感换新
        if (parsed.status() == JwtUtil.Status.EXPIRED) {
            return write401(response, TOKEN_EXPIRED_MSG, TOKEN_EXPIRED_CODE);
        }

        // 8. 签名错/格式错（含旧版 UUID token）
        if (parsed.status() != JwtUtil.Status.VALID) {
            log.warn("token 非法，uri:{}", request.getRequestURI());
            return write401(response, "无权限", 401);
        }

        // 9. 角色被改过：让前端走刷新，刷新时查库拿最新 roleId
        if (!versionMatched) {
            return write401(response, TOKEN_EXPIRED_MSG, TOKEN_EXPIRED_CODE);
        }

        // 10. 管理员权限看 JWT 里的 roleId（版本已校验，是当前角色）
        if (needAdmin && !"1".equals(roleId)) {
            log.warn("不是管理员，userId:{}", parsed.claims().userId());
            return write401(response, "无权限", 401);
        }
        return true;
    }

    // 抽取401返回，统一返回json；40101 专指短 token 过期/角色版本过期
    private boolean write401(HttpServletResponse response, String msg, Integer code) throws IOException {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\"}");
        return false;
    }

    // 限流：HTTP 429 + code 429，前端只提示，不清登录态
    private boolean write429(HttpServletResponse response, String msg) throws IOException {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(429);
        response.setHeader("Retry-After", "60");
        response.getWriter().write("{\"code\":429,\"msg\":\"" + msg + "\"}");
        return false;
    }
}
