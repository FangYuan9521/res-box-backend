package com.resboxcommon.alarm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.resboxcommon.alarm.entity.Alarm;
import com.resboxcommon.alarm.mapper.AlarmMapper;
import com.resboxcommon.alarm.service.AlarmService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AlarmServiceImpl implements AlarmService {
    private final AlarmMapper alarmMapper;

    @Override
    @Async
    public void addAlarm(String content) {
        Alarm alarm = new Alarm();
        alarm.setContent(content);
        alarmMapper.insert(alarm);
    }


}
