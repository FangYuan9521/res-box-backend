package com.resboxinteraction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxinteraction.entity.History;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface HistoryMapper extends BaseMapper<History> {
    @Select("SELECT * FROM history WHERE user_id = #{userId} AND res_id = #{resId}")
    History getByUserIdAndResId(String userId, String resId);

    @Select("SELECT * FROM history WHERE user_id = #{userId} ORDER BY update_at DESC")
    IPage<History> pageList(Page<History> page, String userId);

    @Select("SELECT * FROM history WHERE user_id = #{userId} AND res_id = #{resId}")
    History selectByResIdAndUserId(String userId, String resId);

}
