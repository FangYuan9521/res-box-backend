package com.resbox.common.config;


import com.resbox.common.alarm.service.AlarmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;

import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


import static com.resbox.common.constant.RabbitMQConstant.*;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class RabbitMQConfig {
    private final String X_DEAD_LETTER_EXCHANGE = "x-dead-letter-exchange";
    private final String X_DEAD_LETTER_ROUTING_KEY = "x-dead-letter-routing-key";

    private final AlarmService alarmService;



    // ====================== JSON反序列化 ======================

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("dto");
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);

        // 设置消息转换器
        rabbitTemplate.setMessageConverter(jsonMessageConverter());

        // ========== Confirm 回调：消息是否到达交换机 ==========
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
            if (correlationData == null) {
                return;
            }
            String msgId = correlationData.getId();
            if (ack) {
                log.info("[confirm] 消息投递Broker成功 msgId:{}", msgId);
                // 可在这里：更新消息表状态=投递成功
            } else {
                log.error("[confirm] 消息投递Broker失败 msgId:{},原因:{}", msgId, cause);
                // 可在这里：更新消息表状态=投递失败，等待定时补发
                alarmService.addAlarm("消息投递Broker失败 msgId:" + msgId + ",原因:" + cause);
            }
        });

        // ========== Return 回调：到交换机，但路由不到队列 ==========
        rabbitTemplate.setReturnsCallback(returned -> {
            log.error("[return] 路由失败 exchange:{}, routingKey:{}, msg:{}",
                    returned.getExchange(),
                    returned.getRoutingKey(),
                    returned.getMessage());
            // 路由失败，记录、告警
            alarmService.addAlarm("消息路由失败 exchange:" + returned.getExchange() + ", routingKey:" + returned.getRoutingKey() + ", msg:" + returned.getMessage());
        });

        return rabbitTemplate;
    }

    // ====================== 业务队列 ======================
    // 1. 消息业务队列，绑定DLX，死信路由key：resbox.dlx.msg.key
    @Bean
    public Queue resBoxQueue() {
        return QueueBuilder.durable(MSG_QUEUE)
                .withArgument(X_DEAD_LETTER_EXCHANGE, DLX_EXCHANGE)
                .withArgument(X_DEAD_LETTER_ROUTING_KEY, MSG_DLX_ROUTING_KEY)
                .build();
    }

    // 消息死信队列
    @Bean
    public Queue resBoxDlqQueue() {
        return QueueBuilder.durable(MSG_DLQ_QUEUE).build();
    }

    // 2. 审核业务队列
    @Bean
    public Queue resBoxReviewQueue() {
        return QueueBuilder.durable(REVIEW_QUEUE)
                .withArgument(X_DEAD_LETTER_EXCHANGE, DLX_EXCHANGE)
                .withArgument(X_DEAD_LETTER_ROUTING_KEY, REVIEW_DLX_ROUTING_KEY)
                .build();
    }

    // 审核死信队列
    @Bean
    public Queue resBoxReviewDlqQueue() {
        return QueueBuilder.durable(REVIEW_DLQ_QUEUE).build();
    }

    // 3. 投诉业务队列
    @Bean
    public Queue resBoxComplaintQueue() {
        return QueueBuilder.durable(COMPLAINT_QUEUE)
                .withArgument(X_DEAD_LETTER_EXCHANGE, DLX_EXCHANGE)
                .withArgument(X_DEAD_LETTER_ROUTING_KEY, COMPLAINT_DLX_ROUTING_KEY)
                .build();
    }

    // 投诉死信队列
    @Bean
    public Queue resBoxComplaintDlqQueue() {
        return QueueBuilder.durable(COMPLAINT_DLQ_QUEUE).build();
    }

    // ====================== 交换机 ======================
    // 主业务交换机
    @Bean
    public DirectExchange resBoxExchange(){
        return ExchangeBuilder.directExchange(DIRECT_EXCHANGE).durable(true).build();
    }

    // 死信交换机 DLX
    @Bean
    public DirectExchange resBoxDlxExchange() {
        return ExchangeBuilder.directExchange(DLX_EXCHANGE).durable(true).build();
    }

    // ====================== 绑定关系 ======================
    // 【绑定1】业务消息队列 绑定主交换机
    @Bean
    public Binding resBoxQueueBinding(Queue resBoxQueue, DirectExchange resBoxExchange) {
        return BindingBuilder.bind(resBoxQueue).to(resBoxExchange).with(MSG_ROUTING_KEY);
    }

    // 【绑定2】审核队列 绑定主交换机
    @Bean
    public Binding resBoxReviewQueueBinding(Queue resBoxReviewQueue, DirectExchange resBoxExchange) {
        return BindingBuilder.bind(resBoxReviewQueue).to(resBoxExchange).with(REVIEW_ROUTING_KEY);
    }

    // 【绑定3】消息死信队列 绑定DLX交换机
    @Bean
    public Binding dlqMsgBinding(Queue resBoxDlqQueue, DirectExchange resBoxDlxExchange) {
        return BindingBuilder.bind(resBoxDlqQueue).to(resBoxDlxExchange).with(MSG_DLX_ROUTING_KEY);
    }

    // 【绑定4】审核死信队列 绑定DLX交换机
    @Bean
    public Binding dlqReviewBinding(Queue resBoxReviewDlqQueue, DirectExchange resBoxDlxExchange) {
        return BindingBuilder.bind(resBoxReviewDlqQueue).to(resBoxDlxExchange).with(REVIEW_DLX_ROUTING_KEY);
    }

    // 【绑定5】投诉队列 绑定主交换机
    @Bean
    public Binding resBoxComplaintQueueBinding(Queue resBoxComplaintQueue, DirectExchange resBoxExchange) {
        return BindingBuilder.bind(resBoxComplaintQueue).to(resBoxExchange).with(COMPLAINT_ROUTING_KEY);
    }

    // 【绑定6】投诉死信队列 绑定DLX交换机
    @Bean
    public Binding dlqComplaintBinding(Queue resBoxComplaintDlqQueue, DirectExchange resBoxDlxExchange) {
        return BindingBuilder.bind(resBoxComplaintDlqQueue).to(resBoxDlxExchange).with(COMPLAINT_DLX_ROUTING_KEY);
    }
}
