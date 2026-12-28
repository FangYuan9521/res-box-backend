package com.resbox.audit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.resbox.audit.entity.BanWord;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface BanWordMapper extends BaseMapper<BanWord> {

    void insertBatchIGNORE(List<String> list);
}
