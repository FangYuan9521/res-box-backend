package com.resboxstarter.interceptor;

import com.resboxcommon.face.NeedAdmin;
import com.resboxcommon.face.NeedUser;
import com.resboxcommon.utils.RedisUtil;
import com.resboxcommon.utils.TokenUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

import static com.resboxcommon.constant.RedisConstant.*;


@Slf4j
@Component
@RequiredArgsConstructor
public class AllInterceptor implements HandlerInterceptor {
    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 获取ip
        String ip = request.getHeader("X-Real-IP");
        if(ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        request.setAttribute("ip", ip);

        if(! RedisUtil.slideWindowLimitBan(IP_WINDOW_KEY + ip, IP_BAN_KEY + ip, IP_VIOLATE_KEY + ip)){
            return write401(response, "请求过于频繁");
        }

        log.info("{} {} ip: {}", request.getMethod(), request.getRequestURI(), ip);
        redisTemplate.opsForSet().add(TODAY_IPS_KEY,ip);

        // 2. 不是Controller方法，直接放行（静态资源等）
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        redisTemplate.opsForValue().increment(TODAY_VISIT_KEY);

        String token = request.getHeader("Authorization");

        // 3. 刷新TTL
        if(token != null) {
            TokenUtil.resetTTL(token);
        }

        String userId = TokenUtil.getUserId(token);
        if(userId != null && !userId.isEmpty()){
            if(!RedisUtil.slideWindowLimitBan(USER_WINDOW_KEY + userId, USER_BAN_KEY + userId, USER_VIOLATE_KEY + userId)){
                return write401(response, "请求过于频繁");
            }
        }

        // 4. 拿到方法上的注解
        boolean needAdmin = handlerMethod.hasMethodAnnotation(NeedAdmin.class);
        boolean needUser = handlerMethod.hasMethodAnnotation(NeedUser.class);

        // 5. 不需要鉴权，直接放行
        if (!needAdmin && !needUser) {
            return true;
        }

        // 6. 需要鉴权，但token为空
        if (token == null || token.isBlank()) {
            log.warn("没有token");
            return write401(response, "无权限");
        }

        // 7. 管理员权限校验
        if (needAdmin) {
            if (!TokenUtil.isAdmin(token)) {
                log.warn("不是管理员，token:{}", token);
                return write401(response, "无权限");
            }
        } else {
            // 8. 普通登录校验
            if (!TokenUtil.isLogin(token)) {
                log.warn("用户登录失效，token:{}", token);
                return write401(response, "无权限");
            }
        }
        return true;
    }

    // 抽取401返回，统一返回json
    private boolean write401(HttpServletResponse response, String msg) throws IOException {
        // 1. 设置返回数据类型和字符集

        response.setContentType("application/json;charset=utf-8");
        // 2. 设置返回状态码为401
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("{\"code\":401,\"msg\":\"" + msg + "\"}");
        return false;
    }
}
