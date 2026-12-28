package com.resbox.starter.task;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static com.resbox.common.constant.RedisConstant.TODAY_IPS_KEY;
import static com.resbox.common.constant.RedisConstant.TODAY_VISIT_KEY;

@Component
@RequiredArgsConstructor
public class StatisticTask {
    private final StringRedisTemplate redisTemplate;

    @Scheduled(cron = "0 0 0 * * ?")
    public void refreshTodayStatistics() {
        redisTemplate.opsForValue().set(TODAY_VISIT_KEY, "0");
        redisTemplate.delete(TODAY_IPS_KEY);
    }
}
