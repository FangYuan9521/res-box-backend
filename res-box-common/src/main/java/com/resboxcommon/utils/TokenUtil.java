package com.resboxcommon.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Component;


import java.util.UUID;

import static com.resboxcommon.constant.RedisConstant.*;
import static com.resboxcommon.constant.RedisConstant.TOKEN_EXP;

@RequiredArgsConstructor
@Component
public class TokenUtil {
    private static StringRedisTemplate redisTemplate;

    @Autowired
    public void setRedisTemplate(StringRedisTemplate template) {
        TokenUtil.redisTemplate = template;
    }

    // 创建token
    public static String createToken(){
        return UUID.randomUUID().toString().replace("-", "");
    }

    // 判断是否登录
    public static Boolean isLogin(String token){
        String key = USER_ID_KEY+token;
        return redisTemplate.opsForValue().get(key) != null;
    }

    // 判断是否管理员
    public static Boolean isAdmin(String token){
        // 1. 拼接redis key
        String userId = redisTemplate.opsForValue().get(USER_ID_KEY + token);
        if(userId == null){
            return false;
        }
        // 3. 获取角色id
        String roleKey = USER_ROLE_KEY + userId;
        String roleId = redisTemplate.opsForValue().get(roleKey);
        // 4. 检验用户是否为管理员
        return "1".equals(roleId);
    }

    // 刷新token有效期
    public static void resetTTL(String token){
        String userIdKey = USER_ID_KEY + token;
        String userId = redisTemplate.opsForValue().get(userIdKey);
        if(userId == null || userId.isEmpty()){
            return;
        }
        String roleKey = USER_ROLE_KEY + userId;

        // 获取剩余ttl，单位秒
        Long ttl = redisTemplate.getExpire(userIdKey);
        // ttl == -2 不存在；ttl == -1 永久不过期
        if (ttl == null || ttl <= 0) {
            return;
        }
        // 过半就续期
        if (ttl <= TOKEN_EXP / 2) {
            Expiration expiration = Expiration.seconds(TOKEN_EXP);
            redisTemplate.expire(userIdKey, expiration);
            redisTemplate.expire(roleKey, expiration);
        }
    }

    // 获取用户id
    public static String getUserId(String token){
        String key = USER_ID_KEY+token;
        return redisTemplate.opsForValue().get(key);
    }




}
