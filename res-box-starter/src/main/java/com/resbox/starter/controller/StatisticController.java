package com.resbox.starter.controller;

import com.resbox.common.face.NeedAdmin;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.resbox.api.result.Result;

import static com.resbox.common.constant.RedisConstant.TODAY_IPS_KEY;
import static com.resbox.common.constant.RedisConstant.TODAY_VISIT_KEY;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/statistic")
public class StatisticController {
    private final StringRedisTemplate redisTemplate;

    @GetMapping("/visits")
    @NeedAdmin
    public Result<?> getVisits() {
        String visits = redisTemplate.opsForValue().get(TODAY_VISIT_KEY);
        return Result.success(visits == null ? "0" : visits);
    }

    @GetMapping("/ips")
    @NeedAdmin
    public Result<?> getIps() {
        Long ips = redisTemplate.opsForSet().size(TODAY_IPS_KEY);
        return Result.success(ips == null ? "0" : String.valueOf(ips));
    }

}
