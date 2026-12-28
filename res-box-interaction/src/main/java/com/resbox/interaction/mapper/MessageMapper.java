package com.resbox.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.resbox.interaction.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.resbox.api.interaction.vo.MessageVO;


import java.util.List;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    @Select("SELECT * FROM message WHERE user_id = #{userId}")
    List<MessageVO> getMessageListByUserId(String userId);

    @Select("SELECT * FROM message WHERE user_id = #{userId} AND is_read = 0")
    List<MessageVO> getUnreadMessageListByUserId(String userId);

    @Update("UPDATE message SET is_read = 1 WHERE user_id = #{userId} AND id = #{messageId}")
    void readMessage(String userId, String messageId);

    @Update("UPDATE message SET is_read = 1 WHERE user_id = #{userId} AND is_read = 0")
    void readAllMessage(String userId);
}
