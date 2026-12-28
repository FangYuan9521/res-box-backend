package com.resbox.audit.consumer.service;

import com.resbox.audit.entity.AiReview;
import com.resbox.audit.entity.SafeWord;
import com.resbox.audit.mapper.AiReviewMapper;
import com.resbox.audit.mapper.BanWordMapper;
import com.resbox.audit.mapper.SafeWordMapper;
import com.resbox.common.utils.AiReviewUtil;
import com.resbox.api.dto.MessageDTO;
import com.resbox.api.dto.ReviewMessageDTO;
import com.resbox.api.interaction.service.CommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.resbox.api.resource.service.ResourceService;
import com.resbox.api.resource.vo.ResourceInfoVO;
import com.resbox.api.resource.vo.ResourceVO;
import com.resbox.api.user.service.UserService;

import java.util.List;
import java.util.UUID;

import static com.resbox.common.constant.RabbitMQConstant.DIRECT_EXCHANGE;
import static com.resbox.common.constant.RabbitMQConstant.MSG_ROUTING_KEY;

@RequiredArgsConstructor
@Service
@Slf4j
public class ReviewConsumerService {
    private final BanWordMapper banWordMapper;
    private final AiReviewMapper aiReviewMapper;
    private final SafeWordMapper safeWordMapper;

    private final AiReviewUtil aiReviewUtil;
    private final RabbitTemplate rabbitTemplate;
    private final StringRedisTemplate redisTemplate;

    private final UserService userService;
    private final ResourceService resourceService;
    private final CommentService commentService;

    // 审核消费者业务方法
    @Transactional
    public void reviewFunction(ReviewMessageDTO messageDTO){
        Integer type = messageDTO.getType();
        String targetId = messageDTO.getTargetId();
        StringBuilder builder = new StringBuilder();
        switch (type){
            case 1:{
                builder = new StringBuilder(userService.getUserInfo(targetId).getNickname());
                break;
            }
            case 2:{
                ResourceVO resourceVO = resourceService.getById(targetId);
                builder.append(resourceVO.getTitle()).append("\n");
                for (ResourceInfoVO resourceInfoVO : resourceVO.getInfoList()) {
                    builder.append(resourceInfoVO.getContent()).append("\n");
                }
                break;
            }
            case 3:{
                builder.append(commentService.getCommentById(targetId).getContent());
                break;
            }
            default: {
                log.error("未知类型");
                // 未知类型，直接ack，丢弃这条消息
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
        message.setId(UUID.randomUUID().toString());
        message.setTargetId(targetId);
        message.setUserId(messageDTO.getUserId());
        switch (type){
            case 1:{
                userService.resetNickname(targetId);
                message.setContent("经过AI审核：您举报的用户昵称包含敏感词，已重置");
                message.setType(1);
                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            }
            case 2:{
                resourceService.banResource(targetId);
                message.setContent("经过AI审核：您举报的资源内容包含敏感词，已下架");
                message.setType(2);
                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            }
            case 3:{
                commentService.banComment(targetId);
                message.setType(3);
                message.setContent("经过AI审核：您举报的评论内容包含敏感词，已下架");
                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            }
            default: {
                log.error("未知类型");
                break;
            }
        }
        aiReview.setAiRes(0);
        aiReviewMapper.insert(aiReview);
    }

    public void complaintFunction(ReviewMessageDTO messageDTO){
        Integer type = messageDTO.getType();
        String targetId = messageDTO.getTargetId();

        MessageDTO message = new MessageDTO();
        message.setId(UUID.randomUUID().toString());
        message.setTargetId(targetId);
        message.setUserId(messageDTO.getUserId());

        switch (type){
            case 1:{
                userService.resetNickname(targetId);
                message.setContent("经过人工审核：您举报的用户昵称包含敏感词，已重置");
                message.setType(1);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            } case 2:{
                resourceService.banResource(targetId);
                message.setContent("经过人工审核：您举报的资源内容包含敏感词，已下架");
                message.setType(2);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            } case 3:{
                commentService.banComment(targetId);
                message.setContent("经过人工审核：您举报的评论内容包含敏感词，已下架");
                message.setType(3);

                rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message,new CorrelationData(UUID.randomUUID().toString()));
                break;
            } default: {
                log.error("未知类型");
                break;
            }
        }
    }
}
