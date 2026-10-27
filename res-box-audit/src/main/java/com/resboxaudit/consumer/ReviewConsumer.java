package com.resboxaudit.consumer;



import com.resboxaudit.entity.AiReview;
import com.resboxaudit.entity.SafeWord;
import com.resboxaudit.mapper.AiReviewMapper;
import com.resboxaudit.mapper.BanWordMapper;
import com.resboxaudit.mapper.SafeWordMapper;
import com.resboxcommon.utils.AiReviewUtil;
import dto.MessageDTO;
import dto.ReviewMessageDTO;
import interaction.service.CommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import resource.service.ResourceService;
import resource.vo.ResourceInfoVO;
import resource.vo.ResourceVO;
import user.service.UserService;

import java.util.List;

import static com.resboxcommon.CONST.RabbitMQConst.*;


@Component
@Slf4j
@RequiredArgsConstructor
public class ReviewConsumer {
    private final BanWordMapper banWordMapper;
    private final AiReviewMapper aiReviewMapper;
    private final SafeWordMapper safeWordMapper;

    private final AiReviewUtil aiReviewUtil;
    private final RabbitTemplate rabbitTemplate;

    private final UserService userService;
    private final ResourceService resourceService;
    private final CommentService commentService;

    @RabbitListener(queues = REVIEW_QUEUE)
    @Transactional
    public void consumeReview(ReviewMessageDTO messageDTO) {
        log.info("审核队列消费中。。。");
        Integer type = messageDTO.getType();
        String targetId = messageDTO.getTargetId();
        StringBuilder builder = new StringBuilder();
        switch (type){
            case 1:{
                builder = new StringBuilder(userService.getUserInfo(targetId).getNickname());
                break;
            } case 2:{
                ResourceVO resourceVO = resourceService.getById(targetId);
                builder.append(resourceVO.getTitle()).append("\n");

                for (ResourceInfoVO resourceInfoVO : resourceVO.getInfoList()) {
                    builder.append(resourceInfoVO.getContent()).append("\n");
                }

                break;
            } case 3:{
                builder.append(commentService.getCommentById(targetId).getContent());
                break;
            } default: {
                log.error("未知类型");
                return;
            }
        }
        String content = builder.toString();

        String word = content.trim();
        String md5Hex = DigestUtils.md5Hex(content);
        if(safeWordMapper.selectByWord(md5Hex) != null){
            log.info("该内容已存在安全词库：{}",word);
            return;
        }

        AiReview aiReview = new AiReview();

        aiReview.setType(type);
        aiReview.setTargetId(targetId);
        aiReview.setContent(content);


        List<String> wordList = aiReviewUtil.getBanWord(content);
        if(wordList == null || wordList.isEmpty()){
            log.info("没有敏感词：{}", content);

            aiReview.setAiRes(1);
            aiReviewMapper.insert(aiReview);

            SafeWord safeWord = new SafeWord();
            safeWord.setWordMd5(md5Hex);
            safeWordMapper.insert(safeWord);

            return;
        }

        banWordMapper.insertBatchIGNORE(wordList);

        MessageDTO message = new MessageDTO();
        message.setTargetId(targetId);
        message.setUserId(messageDTO.getUserId());
        switch (type){
            case 1:{
                userService.banNickname(targetId);
                message.setContent("经过AI审核：您举报的用户昵称包含敏感词，已重置");
                message.setType(1);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } case 2:{
                resourceService.banResource(targetId);
                message.setContent("经过AI审核：您举报的资源内容包含敏感词，已下架");
                message.setType(2);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } case 3:{
                commentService.banComment(targetId);
                message.setType(3);
                message.setContent("经过AI审核：您举报的评论内容包含敏感词，已下架");

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } default: {
                log.error("未知类型");
                break;
            }
        }

        aiReview.setAiRes(0);
        aiReviewMapper.insert(aiReview);
    }

    @RabbitListener(queues = REVIEW_DLQ_QUEUE)
    public void consumeReviewFromDLQ() {
        log.error("审核队列出现错误");
    }

    @RabbitListener(queues = COMPLAINT_QUEUE)
    public void consumeComplaint(ReviewMessageDTO messageDTO) {
        log.info("投诉队列消费中。。。");
        Integer type = messageDTO.getType();
        String targetId = messageDTO.getTargetId();

        MessageDTO message = new MessageDTO();
        message.setTargetId(targetId);
        message.setUserId(messageDTO.getUserId());

        switch (type){
            case 1:{
                userService.banNickname(targetId);
                message.setContent("经过人工审核：您举报的用户昵称包含敏感词，已重置");
                message.setType(1);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } case 2:{
                resourceService.banResource(targetId);
                message.setContent("经过人工审核：您举报的资源内容包含敏感词，已下架");
                message.setType(2);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } case 3:{
                commentService.banComment(targetId);
                message.setContent("经过人工审核：您举报的评论内容包含敏感词，已下架");
                message.setType(3);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
                break;
            } default: {
                log.error("未知类型");
                break;
            }
        }
    }

    @RabbitListener(queues = COMPLAINT_DLQ_QUEUE)
    public void consumeComplaintFromDLQ() {
        log.error("投诉队列出现错误");
    }
}
