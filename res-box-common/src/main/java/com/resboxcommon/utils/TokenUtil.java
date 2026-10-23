package com.resboxcommon.utils;

import com.resboxcommon.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Component;


import java.util.UUID;

import static com.resboxcommon.CONST.RedisConst.*;
import static com.resboxcommon.CONST.RedisConst.TOKEN_EXP;

@RequiredArgsConstructor
@Component
public class TokenUtil {
    private static StringRedisTemplate redisTemplate;

    @Autowired
    public void setRedisTemplate(StringRedisTemplate template) {
        TokenUtil.redisTemplate = template;
    }

    public static String createToken(){
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static Boolean isLogin(String token){
        String key = TOKEN_KEY+token;
        return redisTemplate.opsForValue().get(key) != null;
    }

    public static Boolean isAdmin(String token){
        // 1. 拼接redis key
        String key = TOKEN_KEY+token;
        // 2. 获取用户id
        String userId = redisTemplate.opsForValue().get(key);
        if(userId == null){
            throw new BusinessException("无权限");
        }
        // 3. 获取角色id
        String roleId = redisTemplate.opsForValue().get(TOKEN_ROLE_KEY + userId);
        // 4. 检验角色是否为管理员
        return "1".equals(roleId);
    }

    public static void resetTTL(String token){
        String key = TOKEN_KEY+token;
        String userId = redisTemplate.opsForValue().get(key);
        if (userId == null) {
            return;
        }

        Long expire = redisTemplate.getExpire(key);
        if (expire <= TOKEN_EXP/2){
            Expiration expiration = Expiration.seconds(TOKEN_EXP);
            redisTemplate.expire(key, expiration);
            redisTemplate.expire(TOKEN_ROLE_KEY + userId, expiration);
            redisTemplate.expire(TOKEN_USERID_KEY + userId, expiration);
        }
    }

    public static String getUserId(String token){
        String key = TOKEN_KEY+token;
        if (!redisTemplate.hasKey(key)) {
            throw new BusinessException("无权限");
        }
        return redisTemplate.opsForValue().get(key);
    }
}
