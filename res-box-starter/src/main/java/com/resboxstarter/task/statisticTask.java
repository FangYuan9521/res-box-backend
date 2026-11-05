package com.resboxstarter.task;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static com.resboxcommon.constant.RedisConstant.TODAY_IPS_KEY;
import static com.resboxcommon.constant.RedisConstant.TODAY_VISIT_KEY;

@Component
@RequiredArgsConstructor
public class statisticTask {
    private final StringRedisTemplate redisTemplate;

    @Scheduled(cron = "0 0 0 * * ?")
    public void refreshTodayStatistics() {
        redisTemplate.opsForValue().set(TODAY_VISIT_KEY, "0");
        redisTemplate.delete(TODAY_IPS_KEY);
    }
}
