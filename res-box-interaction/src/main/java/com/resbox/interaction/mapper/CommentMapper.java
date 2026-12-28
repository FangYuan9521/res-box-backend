package com.resbox.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.resbox.interaction.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    @Update("UPDATE comment SET status = 0 WHERE id = #{commentId} AND status = 1")
    void deleteComment(String commentId);

    /**
     * 删除父评论时同步删除其下的回复
     */
    @Update("UPDATE comment SET status = 0 WHERE parent_id = #{parentId} AND status = 1")
    void deleteReplies(String parentId);

    /**
     * 主评论按置顶 + 时间倒序；回复按时间正序，方便楼中楼从上往下读
     */
    @Select("SELECT * FROM comment WHERE res_id = #{resId} AND status = 1 ORDER BY is_top DESC, create_at ASC")
    List<Comment> selectByResId(String resId);

    @Update("UPDATE comment SET status = if(status = 1, 0, 1) WHERE id = #{commentId}")
    void changeComment(String commentId);

    @Update("UPDATE comment SET is_top = #{isTop} WHERE id = #{commentId}")
    void updateTop(String commentId, Integer isTop);

    @Update("UPDATE comment SET like_count = like_count + 1 WHERE id = #{commentId}")
    void increaseLike(String commentId);

    @Update("UPDATE comment SET like_count = if(like_count > 0, like_count - 1, 0) WHERE id = #{commentId}")
    void decreaseLike(String commentId);
}
