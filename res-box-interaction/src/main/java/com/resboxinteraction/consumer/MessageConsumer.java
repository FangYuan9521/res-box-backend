package com.resboxinteraction.consumer;


import dto.MessageDTO;
import interaction.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import static com.resboxcommon.constant.RabbitMQConstant.MSG_DLQ_QUEUE;
import static com.resboxcommon.constant.RabbitMQConstant.MSG_QUEUE;


@Component
@Slf4j
@RequiredArgsConstructor
public class MessageConsumer {
    private final MessageService messageService;

    @RabbitListener(queues = MSG_QUEUE)
    public void consumeMessage(MessageDTO message) {
        log.info("消息队列消费中。。。");
        messageService.sendMessage(message);
    }

    @RabbitListener(queues = MSG_DLQ_QUEUE)
    public void consumeMessageFromDLQ() {
        log.error("消息队列出现错误");
    }
}
