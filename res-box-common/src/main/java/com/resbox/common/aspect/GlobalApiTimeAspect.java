package com.resbox.common.aspect;

import com.resbox.common.alarm.service.AlarmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class GlobalApiTimeAspect {

    private final AlarmService alarmService;

    // 拦截所有 @RestController / @Controller
    @Pointcut("@within(org.springframework.web.bind.annotation.RestController) || @within(org.springframework.stereotype.Controller)")
    public void apiCut(){}

    @Around("apiCut()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        Object res;
        try {
            res = pjp.proceed();
        } finally {
            long cost = System.currentTimeMillis() - start;
            String method = pjp.getSignature().toShortString();
            log.info("[接口耗时] {} 耗时: {} ms", method, cost);
            if(cost > 1000){
                alarmService.addAlarm(method + " 耗时: " + cost + " ms");
            }
        }
        return res;
    }
}
