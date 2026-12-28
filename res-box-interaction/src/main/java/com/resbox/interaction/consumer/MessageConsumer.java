package com.resbox.interaction.consumer;


import com.rabbitmq.client.Channel;
import com.resbox.common.alarm.service.AlarmService;
import com.resbox.api.dto.MessageDTO;
import com.resbox.api.interaction.service.MessageService;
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

import static com.resbox.common.constant.RabbitMQConstant.MSG_DLQ_QUEUE;
import static com.resbox.common.constant.RabbitMQConstant.MSG_QUEUE;
import static com.resbox.common.constant.RedisConstant.MQ_MESSAGE_ID_KEY;
import static com.resbox.common.constant.RedisConstant.MQ_MESSAGE_ID_TTL_SECONDS;


@Component
@Slf4j
@RequiredArgsConstructor
public class MessageConsumer {
    private final MessageService messageService;
    private final AlarmService alarmService;

    private final StringRedisTemplate redisTemplate;

    @RabbitListener(queues = MSG_QUEUE)
    public void consumeMessage(MessageDTO message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try{
            if(redisTemplate.hasKey(MQ_MESSAGE_ID_KEY + message.getId())){
                log.info("消息已消费，直接ack:{}", message.getId());
                channel.basicAck(deliveryTag, false);
                return;
            }

            log.info("消息队列消费中。。。");
            messageService.sendMessage(message);
            redisTemplate.opsForValue().set(MQ_MESSAGE_ID_KEY + message.getId(), "1", Expiration.seconds(MQ_MESSAGE_ID_TTL_SECONDS));
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("消息消费异常：{}", e.getMessage());
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("发送nack异常：{}", ex.getMessage());
                alarmService.addAlarm("发送nack异常：" + ex.getMessage());
            }
        }
    }

    @RabbitListener(queues = MSG_DLQ_QUEUE)
    public void consumeMessageFromDLQ(Message message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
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
                alarmService.addAlarm("死信nack失败：" + ex.getMessage());
            }
        }
    }
}
