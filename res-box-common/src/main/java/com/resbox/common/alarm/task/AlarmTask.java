package com.resbox.common.alarm.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.resbox.common.alarm.entity.Alarm;
import com.resbox.common.alarm.mapper.AlarmMapper;
import com.resbox.common.component.MailProperties;
import com.resbox.common.utils.EmailUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;



@Component
@RequiredArgsConstructor
@Slf4j
public class AlarmTask {
    private final EmailUtil emailUtil;
    private final AlarmMapper alarmMapper;
    private final MailProperties mailProperties;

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
            emailUtil.sendEmail(mailProperties.getTo(), "Res-box报警信息", content);
            alarmMapper.updateById(alarmList);
        } catch (Exception e) {
            // 发送失败只记日志：不新增“发送失败”告警，避免 SMTP 长期不可用时每 5 分钟插一条
            log.error("告警邮件发送失败，{} 条告警保留 status=0，下一轮重试", alarmList.size(), e);
        }
    }


}
