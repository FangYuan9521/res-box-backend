package com.resboxinteraction.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.utils.TrieUtil;
import com.resboxinteraction.entity.Comment;
import com.resboxinteraction.mapper.CommentMapper;
import dto.ReviewMessageDTO;
import interaction.service.CommentService;
import interaction.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import result.PageResult;
import user.service.UserService;
import user.vo.UserVO;

import java.util.List;
import java.util.UUID;

import static com.resboxcommon.constant.RabbitMQConstant.DIRECT_EXCHANGE;
import static com.resboxcommon.constant.RabbitMQConstant.REVIEW_ROUTING_KEY;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {
    private final CommentMapper commentMapper;

    private final UserService userService;

    private final RabbitTemplate rabbitTemplate;

    private CommentVO commentToCommentVO(Comment comment) {
        CommentVO commentVO = new CommentVO();
        commentVO.setId(comment.getId());
        commentVO.setUserId(comment.getUserId());
        commentVO.setResId(comment.getResId());
        commentVO.setContent(comment.getContent());
        commentVO.setCreateAt(comment.getCreateAt());
        commentVO.setStatus(comment.getStatus());

        UserVO userVO = null;
        try {
            userVO = userService.getUserInfo(comment.getUserId());
        } catch (BusinessException e) {
            // 用户已注销或被删除时，评论仍需要能正常展示
        }
        commentVO.setUserNickname(userVO == null ? "已注销用户" : userVO.getNickname());

        return commentVO;
    }

    @Override
    public void addComment(String userId, String resId, String content) {
        // 1. 检验评论
        if(content == null || content.isEmpty()){
            throw new BusinessException("内容不能为空");
        }
        // 2. 检验评论内容
        if(TrieUtil.containsBanWord(content)){
            throw new BusinessException("内容非法");
        }
        // 3. 保存评论
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setResId(resId);
        comment.setContent(content);
        commentMapper.insert(comment);

        // 4. 发送审核队列
        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setId(UUID.randomUUID().toString());
        reviewMessageDTO.setTargetId(comment.getId());
        reviewMessageDTO.setContent(content);
        reviewMessageDTO.setType(3);
        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,REVIEW_ROUTING_KEY,reviewMessageDTO,new CorrelationData(UUID.randomUUID().toString()));
    }

    @Override
    public CommentVO getCommentById(String commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if(comment == null){
            throw new BusinessException("评论不存在");
        }
        return commentToCommentVO(comment);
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
        if(comment == null){
            throw new BusinessException("评论不存在");
        }
        comment.setStatus(0);
        commentMapper.updateById(comment);
    }

    @Override
    public List<CommentVO> pageComment(String resId) {
        List<Comment> comments = commentMapper.selectByResId(resId);
        return comments.stream().map(this::commentToCommentVO).toList();
    }

    @Override
    public PageResult<CommentVO> getCommentList(Integer pageSize, Integer pageNum) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        IPage<Comment> commentIPage = commentMapper.selectPage(page,null);

        List<CommentVO> list = commentIPage.getRecords().stream().map(this::commentToCommentVO).toList();
        return new PageResult<>(list, commentIPage.getTotal(), commentIPage.getCurrent(), commentIPage.getSize(), commentIPage.getPages());
    }

    @Override
    public void changeComment(String commentId) {
        commentMapper.changeComment(commentId);
    }
}
