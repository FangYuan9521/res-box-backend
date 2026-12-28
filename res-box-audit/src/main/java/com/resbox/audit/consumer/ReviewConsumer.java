package com.resbox.audit.consumer;



import com.rabbitmq.client.Channel;
import com.resbox.audit.consumer.service.ReviewConsumerService;
import com.resbox.common.alarm.service.AlarmService;
import com.resbox.api.dto.ReviewMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;


import static com.resbox.common.constant.RabbitMQConstant.*;
import static com.resbox.common.constant.RedisConstant.MQ_MESSAGE_ID_KEY;
import static com.resbox.common.constant.RedisConstant.MQ_MESSAGE_ID_TTL_SECONDS;


@Component
@Slf4j
@RequiredArgsConstructor
public class ReviewConsumer {
    private final ReviewConsumerService reviewConsumerService;
    private final AlarmService alarmService;

    private final StringRedisTemplate redisTemplate;

    @RabbitListener(queues = REVIEW_QUEUE)
    public void consumeReview(ReviewMessageDTO messageDTO,
                              Channel channel,
                              @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            if(redisTemplate.hasKey(MQ_MESSAGE_ID_KEY + messageDTO.getId())){
                log.info("消息已处理过，直接ack:{}", messageDTO.getId());
                channel.basicAck(deliveryTag, false);
                return;
            }
            log.info("审核队列消费中。。。");
            reviewConsumerService.reviewFunction(messageDTO);

            // 全部业务正常完成，ack
            redisTemplate.opsForValue().set(MQ_MESSAGE_ID_KEY + messageDTO.getId(), "1", Expiration.seconds(MQ_MESSAGE_ID_TTL_SECONDS));
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("审核消费异常", e);
            // 第三个参数 false：不重回原队列，路由到死信
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("发送nack失败", ex);
                alarmService.addAlarm("发送nack失败：" + ex.getMessage());
            }
        }
    }


    @RabbitListener(queues = REVIEW_DLQ_QUEUE)
    public void consumeReviewFromDLQ(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            String body = new String(message.getBody());
            alarmService.addAlarm("MQ死信消息：" + body);
            // 死信告警入库成功后ack，不再重复投递这条死信
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("死信告警入库失败", e);
            try {
                // 死信告警入库失败，丢弃，避免无限循环
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("死信nack失败", ex);
            }
        }
    }

    @RabbitListener(queues = COMPLAINT_QUEUE)
    public void consumeComplaint(ReviewMessageDTO messageDTO, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try{
            if(redisTemplate.hasKey(MQ_MESSAGE_ID_KEY + messageDTO.getId())){
                log.info("消息已处理过，直接ack:{}", messageDTO.getId());
                channel.basicAck(deliveryTag, false);
                return;
            }

            log.info("投诉队列消费中。。。");
            reviewConsumerService.complaintFunction(messageDTO);

            // 与审核队列保持一致：成功后写幂等标记，避免重复投诉重复处置
            redisTemplate.opsForValue().set(MQ_MESSAGE_ID_KEY + messageDTO.getId(), "1", Expiration.seconds(MQ_MESSAGE_ID_TTL_SECONDS));
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("投诉消费异常", e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("发送nack失败", ex);
                alarmService.addAlarm("发送nack失败：" + ex.getMessage());
            }
        }
    }

    @RabbitListener(queues = COMPLAINT_DLQ_QUEUE)
    public void consumeComplaintFromDLQ(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            String body = new String(message.getBody());
            alarmService.addAlarm("MQ死信消息：" + body);
            // 死信告警入库成功后ack，不再重复投递这条死信
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("死信告警入库失败", e);
            try {
                // 死信告警入库失败，丢弃，避免无限循环
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("死信nack失败", ex);
            }
        }
    }
}
