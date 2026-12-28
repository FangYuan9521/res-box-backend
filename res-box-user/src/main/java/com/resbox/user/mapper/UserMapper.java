package com.resbox.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("select * from user where username=#{username} and status = 1")
    User selectByUsername(String username);

    @Update("update user set role_id=#{roleId} where id=#{userId}")
    void updateRole(String userId, String roleId);

    @Update("update user set status = if(status=1,0,1) where id=#{userId}")
    void changeStatus(String userId);

    @Update("update user set nickname=username where id=#{userId}")
    void resetNickname(String userId);
}
