package com.resbox.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.interaction.entity.Collect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CollectMapper extends BaseMapper<Collect> {
    @Select("SELECT * FROM collect WHERE user_id = #{userId} AND res_id = #{resId}")
    Collect isCollect(String userId, String resId);

    @Select("SELECT * FROM collect WHERE user_id = #{userId} ORDER BY update_at DESC")
    IPage<Collect> pageCollect(String userId, Page<Collect> page);
}
