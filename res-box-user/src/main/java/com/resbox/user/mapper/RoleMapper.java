package com.resbox.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.user.entity.Role;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RoleMapper extends BaseMapper<Role> {
    @Select("SELECT role_name FROM role WHERE id = #{roleId}")
    String getRoleNameById(String roleId);
}
