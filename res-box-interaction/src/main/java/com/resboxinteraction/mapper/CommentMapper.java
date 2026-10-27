package com.resboxinteraction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

    @Update("UPDATE comment SET status = if(status = 1, 0, 1) WHERE id = #{commentId}")
    void changeComment(String commentId);
}
