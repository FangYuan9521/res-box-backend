package com.resboxinteraction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import com.resboxinteraction.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    @Update("UPDATE comment SET status = 0 WHERE id = #{commentId} AND status = 1")
    void deleteComment(String commentId);

    @Select("SELECT * FROM comment WHERE res_id = #{resId} AND status = 1")
    List<Comment> selectByResId(String resId);
}
