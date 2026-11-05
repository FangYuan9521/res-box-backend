package com.resboxresource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resboxresource.entity.Resource;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;
import resource.vo.ResourceVO;


import java.util.List;

@Mapper
public interface ResourceMapper extends BaseMapper<Resource> {
    IPage<Resource> list(Page<Resource> page, String input, String categoryId, Integer sortType);

    IPage<Resource> getHistory(Page<Resource> page, String userId, String input);

    IPage<Resource> getStar(Page<Resource> page, String userId, String input);

    List<Resource> listByIds(List<String> resIds);

    @Update("update resource set page_view = page_view + 1 where id = #{resId}")
    void addView(String resId);

    @Update("update resource set star = resource.star + 1 where id = #{resId}")
    void addStar(String resId);

    @Update("update resource set star = resource.star - 1 where id = #{resId}")
    void deductStar(String resId);

    @Update("update resource set status = if(status = 1, 0, 1) where id = #{resId}")
    void changeStatus(String resId);

    IPage<Resource> listAdmin(Page<Resource> page, String input, String categoryId, Integer sortType);

    ResourceVO selectByIdVO(String resId);
}
