package com.resbox.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.resbox.interaction.entity.CommentLike;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CommentLikeMapper extends BaseMapper<CommentLike> {
    @Select("SELECT COUNT(1) FROM comment_like WHERE user_id = #{userId} AND comment_id = #{commentId}")
    int countByUserAndComment(String userId, String commentId);

    @Delete("DELETE FROM comment_like WHERE user_id = #{userId} AND comment_id = #{commentId}")
    void deleteByUserAndComment(String userId, String commentId);

    /**
     * 当前用户在某个资源下已经点过赞的评论 id
     */
    @Select("SELECT cl.comment_id FROM comment_like cl JOIN comment c ON c.id = cl.comment_id " +
            "WHERE cl.user_id = #{userId} AND c.res_id = #{resId}")
    List<String> selectLikedCommentIds(String userId, String resId);
}
