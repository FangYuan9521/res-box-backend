package com.resboxresource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resboxresource.entity.ResourceInfo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Set;

@Mapper
public interface ResourceInfoMapper extends BaseMapper<ResourceInfo> {

    @Select("SELECT * FROM resource_info WHERE res_id = #{resId}")
    List<ResourceInfo> selectByResId(String resId);

    @Delete("DELETE FROM resource_info WHERE res_id = #{resId}")
    void deleteByResId(String resId);

    @Select("SELECT id FROM resource_info WHERE res_id = #{resId}")
    Set<String> selectIdByResId(String resId);
}
