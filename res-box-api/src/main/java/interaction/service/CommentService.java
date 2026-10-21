package interaction.service;

public interface CommentService {
    void addComment(String userId, String resId, String content);

    void deleteComment(String userId, String commentId);

    void deleteCommentAdmin(String userId, String commentId);

    void banComment(String targetId);
}
