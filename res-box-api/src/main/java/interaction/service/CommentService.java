package interaction.service;

import interaction.vo.CommentVO;

import java.util.List;

public interface CommentService {
    void addComment(String userId, String resId, String content);

    CommentVO getCommentById(String commentId);

    void deleteComment(String userId, String commentId);

    void deleteCommentAdmin(String userId, String commentId);

    void banComment(String targetId);

    List<CommentVO> pageComment(String resId);
}
