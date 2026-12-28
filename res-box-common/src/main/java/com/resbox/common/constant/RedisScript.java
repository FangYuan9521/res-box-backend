package com.resbox.common.constant;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

public class RedisScript {
    // 滑动窗口限流脚本(带禁用功能)
    public static final DefaultRedisScript<Long> SLIDE_WINDOW_BAN_SCRIPT = new DefaultRedisScript<>();

    // 滑动窗口限流脚本(不带禁用功能)
    public static final DefaultRedisScript<Long> SLIDE_WINDOW_SCRIPT = new DefaultRedisScript<>();

    static {
        SLIDE_WINDOW_BAN_SCRIPT.setLocation(new ClassPathResource("lua/slideWindowLimit.lua"));
        SLIDE_WINDOW_BAN_SCRIPT.setResultType(Long.class);

        SLIDE_WINDOW_SCRIPT.setLocation(new ClassPathResource("lua/slideWindow.lua"));
        SLIDE_WINDOW_SCRIPT.setResultType(Long.class);
    }
}
