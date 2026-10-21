package com.resboxinteraction.impl;

import com.resboxinteraction.entity.Comment;
import com.resboxinteraction.mapper.CommentMapper;
import interaction.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {
    private final CommentMapper commentMapper;

    @Override
    public void addComment(String userId, String resId, String content) {
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setResId(resId);
        comment.setContent(content);
        commentMapper.insert(comment);
    }

    @Override
    public void deleteComment(String userId, String commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment != null && comment.getUserId().equals(userId)) {
            commentMapper.deleteComment(commentId);
        }
    }

    @Override
    public void deleteCommentAdmin(String userId, String commentId) {
        commentMapper.deleteComment(commentId);
    }

    @Override
    public void banComment(String targetId) {
        Comment comment = commentMapper.selectById(targetId);
        comment.setStatus(0);
        commentMapper.updateById(comment);
    }
}
