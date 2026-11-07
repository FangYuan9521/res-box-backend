package com.resboxinteraction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxinteraction.entity.Complaint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;


@Mapper
public interface ComplaintMapper extends BaseMapper<Complaint> {
    @Select("SELECT * FROM complaint")
    IPage<Complaint> getComplaintList(Page<Complaint> page);
}
