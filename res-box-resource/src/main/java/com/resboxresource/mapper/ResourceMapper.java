package com.resboxresource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resboxresource.entity.Resource;

import org.apache.ibatis.annotations.Mapper;


import java.util.List;

@Mapper
public interface ResourceMapper extends BaseMapper<Resource> {
    IPage<Resource> list(Page<Resource> page, String input, String categoryId, Integer sortType);

    IPage<Resource> getHistory(Page<Resource> page, String userId, String input);

    IPage<Resource> getStar(Page<Resource> page, String userId, String input);

    List<Resource> listByIds(List<String> resIds);
}
