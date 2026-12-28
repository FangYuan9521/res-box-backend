package com.resbox.common.service;

import com.resbox.common.exception.BusinessException;
import com.resbox.common.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.resbox.api.user.vo.LoginVO;

import java.time.Duration;
import java.util.UUID;

import static com.resbox.common.constant.RedisConstant.*;

/**
 * 双 token 签发/刷新：
 * - accessToken：JWT（userId + roleId + roleVersion），默认 30 分钟，服务端不存
 * - refreshToken：UUID，Redis 存 userId，默认 7 天；每次刷新轮换并重置 TTL
 * - 角色不再写 user:role，刷新时由 user 模块查库拿最新 roleId
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthTokenService {

    private final StringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;

    /** 登录成功后签发一对 token（refresh token 为全新 UUID） */
    public LoginVO issue(String userId, String roleId, long roleVersion) {
        String refreshToken = newRefreshToken();
        redisTemplate.opsForValue().set(REFRESH_TOKEN_KEY + refreshToken, userId,
                Duration.ofSeconds(REFRESH_TOKEN_EXP));
        return build(userId, roleId, roleVersion, refreshToken);
    }

    /**
     * 校验长 token 并返回 userId，不改 TTL、不轮换。
     * 调用方查库确认用户仍存在后，再调用 {@link #rotate}。
     */
    public String requireUserId(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException("缺少刷新凭证");
        }
        String userId = redisTemplate.opsForValue().get(REFRESH_TOKEN_KEY + refreshToken);
        if (userId == null || userId.isBlank()) {
            throw new BusinessException("登录已过期，请重新登录");
        }
        return userId;
    }

    /**
     * 刷新即轮换：旧长 token 删除，新长 token 写入并重置 7 天 TTL。
     * 同一旧 token 只能成功刷新一次。
     */
    public LoginVO rotate(String oldRefreshToken, String userId, String roleId, long roleVersion) {
        String oldKey = REFRESH_TOKEN_KEY + oldRefreshToken;
        // GETDEL：旧 token 原子消费，避免并发刷新各自换出一个新 token
        String storedUserId = redisTemplate.opsForValue().getAndDelete(oldKey);
        if (storedUserId == null || !storedUserId.equals(userId)) {
            throw new BusinessException("登录已过期，请重新登录");
        }

        String newRefreshToken = newRefreshToken();
        redisTemplate.opsForValue().set(REFRESH_TOKEN_KEY + newRefreshToken, userId,
                Duration.ofSeconds(REFRESH_TOKEN_EXP));

        return build(userId, roleId, roleVersion, newRefreshToken);
    }

    /** 当前角色版本；未设置过视为 0 */
    public long currentRoleVersion(String userId) {
        String value = redisTemplate.opsForValue().get(USER_ROLE_VERSION_KEY + userId);
        if (value == null || value.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            log.warn("角色版本值非法，按 0 处理，userId:{} value:{}", userId, value);
            return 0L;
        }
    }

    /** 角色变更：版本 +1，已签发的短 token 下一次请求即失效 */
    public void bumpRoleVersion(String userId) {
        redisTemplate.opsForValue().increment(USER_ROLE_VERSION_KEY + userId);
    }

    /** 登出：删掉当前长 token；短 token 无状态，等它自然过期 */
    public void revoke(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        redisTemplate.delete(REFRESH_TOKEN_KEY + refreshToken);
    }

    private String newRefreshToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private LoginVO build(String userId, String roleId, long roleVersion, String refreshToken) {
        LoginVO vo = new LoginVO();
        vo.setAccessToken(jwtUtil.createAccessToken(userId, roleId, roleVersion));
        vo.setRefreshToken(refreshToken);
        vo.setExpiresIn(jwtUtil.getAccessExpSeconds());
        vo.setRefreshExpiresIn(REFRESH_TOKEN_EXP);
        return vo;
    }
}
