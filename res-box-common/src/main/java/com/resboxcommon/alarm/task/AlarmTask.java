package com.resboxcommon.alarm.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.resboxcommon.alarm.entity.Alarm;
import com.resboxcommon.alarm.mapper.AlarmMapper;
import com.resboxcommon.alarm.service.AlarmService;
import com.resboxcommon.utils.EmailUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.resboxcommon.constant.EmailConstant.EMAIL_TO;

@Component
@RequiredArgsConstructor
@Slf4j
public class AlarmTask {
    private final EmailUtil emailUtil;
    private final AlarmService alarmService;
    private final AlarmMapper alarmMapper;

    @Scheduled(cron = "0 */5 * * * ?")
    public void sendAlarmEmail() {
        StringBuilder builder = new StringBuilder();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        LambdaQueryWrapper<Alarm> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Alarm::getStatus, 0);
        List<Alarm> alarmList = alarmMapper.selectList(queryWrapper);

        if (alarmList == null || alarmList.isEmpty()) {
            return;
        }

        for (Alarm alarm : alarmList) {
            String timeStr = alarm.getCreateAt().format(formatter);
            builder.append(timeStr)
                    .append("：")
                    .append(alarm.getContent())
                    .append("\n");

            // 更新告警状态
            alarm.setStatus(1);
        }

        String content = builder.toString();

        try {
            emailUtil.sendEmail(EMAIL_TO, "Res-box报警信息", content);
            alarmMapper.updateById(alarmList);
        } catch (Exception e) {
            log.error("告警邮件发送失败", e);
            // 发送失败：不更新status，下一轮定时继续重试告警
            alarmService.addAlarm("告警邮件发送失败：" + e.getMessage());
        }
    }


}
