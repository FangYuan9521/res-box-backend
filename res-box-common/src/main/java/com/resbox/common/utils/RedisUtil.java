package com.resbox.common.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import static com.resbox.common.constant.RedisConstant.*;
import static com.resbox.common.constant.RedisScript.SLIDE_WINDOW_BAN_SCRIPT;
import static com.resbox.common.constant.RedisScript.SLIDE_WINDOW_SCRIPT;

@RequiredArgsConstructor
@Component
public class RedisUtil {
    private static StringRedisTemplate redisTemplate;
    private static ObjectMapper objectMapper;

    private static final Random RANDOM = new Random();
    private static final ConcurrentHashMap<String, Object> LOCK_POOL = new ConcurrentHashMap<>();

    @Autowired
    public void setRedisTemplate(StringRedisTemplate template) {
        RedisUtil.redisTemplate = template;
    }

    @Autowired
    public void setObjectMapper(ObjectMapper objectMapper) {
        RedisUtil.objectMapper = objectMapper;
    }

    // 滑动窗口限流(带封禁功能)
    public static boolean slideWindowLimitBan(String windowKey, String banKey, String violateKey) {

        Long res = redisTemplate.execute(SLIDE_WINDOW_BAN_SCRIPT,
                List.of(windowKey,banKey,violateKey),
                String.valueOf(60000L),
                String.valueOf(300L),
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(60000L),
                String.valueOf(86400000L),
                String.valueOf(10L),
                String.valueOf(604800000L)
        );
        return res != null && res == 1;
    }

    // 滑动窗口限流(不带封禁功能)
    public static boolean slideWindowLimit(String windowKey) {
        Long res = redisTemplate.execute(SLIDE_WINDOW_SCRIPT,
                List.of(windowKey),
                String.valueOf(60000L),
                String.valueOf(60L),
                String.valueOf(System.currentTimeMillis())
        );
        return res != null && res == 1;
    }

    // 缓存查询
    public static <T,R> T getCacheString(String keyHead, R id, Class<T> clazz, Function<R, T> dbFunction){
        // 1. 生成key
        String key = keyHead + id;

        // 2. 从redis中获取缓存
        String entityJson;

        // 3. redis服务异常，从数据库中获取
        try{
            entityJson = redisTemplate.opsForValue().get(key);
        }catch (Exception e){
            return dbFunction.apply(id);
        }

        // 4. 处理缓存为空的情况
        if(CACHE_NULL_PLACEHOLDER.equals(entityJson)){
            return null;
        }

        // 5. 反序列化并返回
        T entity = null;
        if(entityJson == null || entityJson.isEmpty()){
            // 使用ConcurrentHashMap来存储锁对象
            Object lock = LOCK_POOL.computeIfAbsent(key, k -> new Object());
            synchronized (lock) {
                // 锁内二次校验
                String doubleCheck = redisTemplate.opsForValue().get(key);

                if (doubleCheck != null && !doubleCheck.isEmpty()) {
                    // 已经被别的线程回填，直接走解析逻辑
                    try {
                        entity = objectMapper.readValue(doubleCheck, clazz);
                    } catch (Exception e) {
                        // 反序列化失败，删除缓存并从数据库中获取，并设置缓存
                        redisTemplate.delete(key);
                        entity = dbFunction.apply(id);
                        redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(entity), Expiration.seconds(CACHE_DATA_TTL_SECONDS + RANDOM.nextInt(300)));
                    }
                    return entity;
                }

                // 从数据库中获取
                entity = dbFunction.apply(id);
                if(entity == null){
                    // 缓存中不存在，设置空值缓存
                    redisTemplate.opsForValue().set(key,CACHE_NULL_PLACEHOLDER, Expiration.seconds(CACHE_NULL_TTL_SECONDS));
                }else{
                    // 缓存中存在，设置正常缓存
                    redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(entity), Expiration.seconds(CACHE_DATA_TTL_SECONDS + RANDOM.nextInt(300)));
                }
            }
        }else{
            // 缓存中存在，反序列化并返回
            try {
                entity = objectMapper.readValue(entityJson, clazz);
            } catch (Exception e) {
                // 反序列化失败，删除缓存并从数据库中获取，并设置缓存
                redisTemplate.delete(key);
                entity = dbFunction.apply(id);
                redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(entity), Expiration.seconds(CACHE_DATA_TTL_SECONDS + RANDOM.nextInt(300)));
            }
        }

        return entity;
    }
}
