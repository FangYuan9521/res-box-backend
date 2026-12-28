package com.resbox.api.interaction.service;

import com.resbox.api.interaction.vo.CommentVO;
import com.resbox.api.result.PageResult;

import java.util.List;

public interface CommentService {
    void addComment(String userId, String resId, String content, String parentId);

    CommentVO getCommentById(String commentId);

    void deleteComment(String userId, String commentId);

    void deleteCommentAdmin(String userId, String commentId);

    void banComment(String targetId);

    List<CommentVO> pageComment(String resId, String userId);

    PageResult<CommentVO> getCommentList(Integer pageSize, Integer pageNum);

    void changeComment(String commentId);

    /**
     * 置顶 / 取消置顶评论，仅主评论可置顶
     */
    void topComment(String commentId, Integer isTop);

    /**
     * 点赞 / 取消点赞，返回操作后当前用户是否已点赞
     */
    boolean likeComment(String userId, String commentId);
}
