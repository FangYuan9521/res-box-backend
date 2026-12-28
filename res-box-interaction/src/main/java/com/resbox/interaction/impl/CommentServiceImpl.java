package com.resbox.interaction.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.common.exception.BusinessException;
import com.resbox.common.utils.TrieUtil;
import com.resbox.interaction.entity.Comment;
import com.resbox.interaction.entity.CommentLike;
import com.resbox.interaction.mapper.CommentLikeMapper;
import com.resbox.interaction.mapper.CommentMapper;
import com.resbox.api.dto.MessageDTO;
import com.resbox.api.dto.ReviewMessageDTO;
import com.resbox.api.interaction.service.CommentService;
import com.resbox.api.interaction.service.MessageService;
import com.resbox.api.interaction.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import com.resbox.api.result.PageResult;
import com.resbox.api.user.service.UserService;
import com.resbox.api.user.vo.UserVO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.resbox.common.constant.RabbitMQConstant.DIRECT_EXCHANGE;
import static com.resbox.common.constant.RabbitMQConstant.REVIEW_ROUTING_KEY;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentServiceImpl implements CommentService {
    private static final int SNIPPET_LENGTH = 30;

    private final CommentMapper commentMapper;

    private final CommentLikeMapper commentLikeMapper;

    private final UserService userService;

    private final MessageService messageService;

    private final RabbitTemplate rabbitTemplate;

    private CommentVO commentToCommentVO(Comment comment) {
        CommentVO commentVO = new CommentVO();
        commentVO.setId(comment.getId());
        commentVO.setUserId(comment.getUserId());
        commentVO.setResId(comment.getResId());
        commentVO.setParentId(comment.getParentId());
        commentVO.setContent(comment.getContent());
        commentVO.setCreateAt(comment.getCreateAt());
        commentVO.setStatus(comment.getStatus());
        commentVO.setIsTop(comment.getIsTop() == null ? 0 : comment.getIsTop());
        commentVO.setLikeCount(comment.getLikeCount() == null ? 0 : comment.getLikeCount());
        commentVO.setLiked(false);
        commentVO.setUserNickname(nicknameOf(comment.getUserId()));

        return commentVO;
    }

    private String nicknameOf(String userId) {
        UserVO userVO = null;
        try {
            userVO = userService.getUserInfo(userId);
        } catch (BusinessException e) {
            // 用户已注销或被删除时，评论仍需要能正常展示
        }
        return userVO == null ? "已注销用户" : userVO.getNickname();
    }

    private String snippet(String content) {
        if (content == null) {
            return "";
        }
        String text = content.replaceAll("\\s+", " ").trim();
        return text.length() <= SNIPPET_LENGTH ? text : text.substring(0, SNIPPET_LENGTH) + "…";
    }

    /**
     * 被点赞 / 被回复时给评论作者发站内消息；自己操作自己的评论不发
     */
    private void notifyAuthor(String authorId, String actorId, String content) {
        if (authorId == null || authorId.equals(actorId)) {
            return;
        }
        MessageDTO messageDTO = new MessageDTO();

        messageDTO.setId(UUID.randomUUID().toString());
        messageDTO.setUserId(authorId);
        messageDTO.setTargetId(authorId);
        messageDTO.setContent(content);
        // 0 为普通通知，避免走到昵称重置分支
        messageDTO.setType(0);
        messageService.sendMessage(messageDTO);
    }

    @Override
    public void addComment(String userId, String resId, String content, String parentId) {
        // 1. 检验评论
        if (content == null || content.isEmpty()) {
            throw new BusinessException("内容不能为空");
        }
        // 2. 检验评论内容
        if (TrieUtil.containsBanWord(content)) {
            throw new BusinessException("内容非法");
        }

        // 3. 楼中楼：父评论必须存在且属于同一资源
        Comment parent = null;
        if (parentId != null && !parentId.isEmpty()) {
            parent = commentMapper.selectById(parentId);
            if (parent == null || parent.getStatus() == null || parent.getStatus() != 1) {
                throw new BusinessException("回复的评论不存在");
            }
            if (!resId.equals(parent.getResId())) {
                throw new BusinessException("回复的评论不属于该资源");
            }
        }

        // 4. 保存评论
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setResId(resId);
        comment.setParentId(parent == null ? null : parent.getId());
        comment.setContent(content);
        comment.setStatus(1);
        comment.setIsTop(0);
        comment.setLikeCount(0);
        commentMapper.insert(comment);

        // 5. 被回复时通知父评论作者
        if (parent != null) {
            notifyAuthor(parent.getUserId(), userId,
                    "「" + nicknameOf(userId) + "」回复了你的评论：" + snippet(content));
        }

        // 6. 发送审核队列
        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setId(UUID.randomUUID().toString());
        reviewMessageDTO.setTargetId(comment.getId());
        reviewMessageDTO.setContent(content);
        reviewMessageDTO.setType(3);
        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO, new CorrelationData(UUID.randomUUID().toString()));
    }

    @Override
    public CommentVO getCommentById(String commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        return commentToCommentVO(comment);
    }

    @Override
    public void deleteComment(String userId, String commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment != null && comment.getUserId().equals(userId)) {
            commentMapper.deleteComment(commentId);
            commentMapper.deleteReplies(commentId);
        }
    }

    @Override
    public void deleteCommentAdmin(String userId, String commentId) {
        commentMapper.deleteComment(commentId);
        commentMapper.deleteReplies(commentId);
    }

    @Override
    public void banComment(String targetId) {
        Comment comment = commentMapper.selectById(targetId);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        comment.setStatus(0);
        commentMapper.updateById(comment);
        // 主评论被屏蔽时，其下的回复一并隐藏
        if (comment.getParentId() == null || comment.getParentId().isEmpty()) {
            commentMapper.deleteReplies(targetId);
        }
    }

    @Override
    public List<CommentVO> pageComment(String resId, String userId) {
        List<Comment> comments = commentMapper.selectByResId(resId);
        if (comments.isEmpty()) {
            return List.of();
        }

        Map<String, CommentVO> index = new HashMap<>(comments.size());
        for (Comment comment : comments) {
            index.put(comment.getId(), commentToCommentVO(comment));
        }

        // 当前登录用户点过赞的评论
        Set<String> likedIds = new HashSet<>();
        if (userId != null && !userId.isEmpty()) {
            likedIds.addAll(commentLikeMapper.selectLikedCommentIds(userId, resId));
        }

        List<CommentVO> roots = new ArrayList<>();
        for (Comment comment : comments) {
            CommentVO vo = index.get(comment.getId());
            vo.setLiked(likedIds.contains(vo.getId()));

            String parentId = comment.getParentId();
            CommentVO parent = parentId == null ? null : index.get(parentId);
            if (parent == null) {
                // 主评论；父评论已被删除的孤立回复也提升为主评论，避免丢内容
                roots.add(vo);
            } else {
                vo.setReplyToNickname(parent.getUserNickname());
                parent.getChildren().add(vo);
            }
        }

        // 主评论：置顶优先，其次按时间倒序（新的在上）；楼中楼按时间正序
        roots.sort(Comparator
                .comparing((CommentVO vo) -> vo.getIsTop() == null ? 0 : vo.getIsTop(), Comparator.reverseOrder())
                .thenComparing(CommentVO::getCreateAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CommentVO::getId, Comparator.reverseOrder()));
        for (CommentVO root : roots) {
            root.getChildren().sort(Comparator
                    .comparing(CommentVO::getCreateAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(CommentVO::getId));
        }

        return roots;
    }

    @Override
    public PageResult<CommentVO> getCommentList(Integer pageSize, Integer pageNum) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        IPage<Comment> commentIPage = commentMapper.selectPage(page, null);

        List<CommentVO> list = commentIPage.getRecords().stream().map(this::commentToCommentVO).toList();
        return new PageResult<>(list, commentIPage.getTotal(), commentIPage.getCurrent(), commentIPage.getSize(), commentIPage.getPages());
    }

    @Override
    public void changeComment(String commentId) {
        commentMapper.changeComment(commentId);
    }

    @Override
    public void topComment(String commentId, Integer isTop) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        if (comment.getParentId() != null && !comment.getParentId().isEmpty()) {
            throw new BusinessException("只能置顶主评论");
        }
        commentMapper.updateTop(commentId, isTop == null || isTop != 1 ? 0 : 1);
    }

    @Override
    public boolean likeComment(String userId, String commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getStatus() == null || comment.getStatus() != 1) {
            throw new BusinessException("评论不存在");
        }

        // 已点赞则取消，未点赞则点赞
        if (commentLikeMapper.countByUserAndComment(userId, commentId) > 0) {
            commentLikeMapper.deleteByUserAndComment(userId, commentId);
            commentMapper.decreaseLike(commentId);
            return false;
        }

        CommentLike commentLike = new CommentLike();
        commentLike.setUserId(userId);
        commentLike.setCommentId(commentId);
        try {
            commentLikeMapper.insert(commentLike);
            commentMapper.increaseLike(commentId);
        } catch (DuplicateKeyException e) {
            // 并发重复点赞：唯一索引兜底，视为已点赞，不再加计数
            log.info("并发重复点赞，忽略：user={}, comment={}", userId, commentId);
            return true;
        }

        notifyAuthor(comment.getUserId(), userId,
                "「" + nicknameOf(userId) + "」赞了你的评论：" + snippet(comment.getContent()));
        return true;
    }
}
