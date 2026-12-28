package com.resbox.common.alarm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.common.alarm.entity.Alarm;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AlarmMapper extends BaseMapper<Alarm> {
}
