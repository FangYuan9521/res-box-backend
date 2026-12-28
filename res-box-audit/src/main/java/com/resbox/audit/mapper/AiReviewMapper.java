package com.resbox.audit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.audit.entity.AiReview;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AiReviewMapper extends BaseMapper<AiReview> {
}
