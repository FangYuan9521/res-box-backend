package com.resbox.common.constant;

public class RabbitMQConstant {
    public static final String DIRECT_EXCHANGE = "resbox.exchange";
    public static final String DLX_EXCHANGE = "resbox.dlx.exchange";

    public static final String MSG_QUEUE = "resbox.message.queue";
    public static final String MSG_DLQ_QUEUE = "resbox.message.dlq.queue";
    public static final String MSG_ROUTING_KEY = "resbox.msg.key";
    public static final String MSG_DLX_ROUTING_KEY = "resbox.dlx.msg.key";

    public static final String REVIEW_QUEUE = "resbox.review.queue";
    public static final String REVIEW_DLQ_QUEUE = "resbox.review.dlq.queue";
    public static final String REVIEW_ROUTING_KEY = "resbox.review.key";
    public static final String REVIEW_DLX_ROUTING_KEY = "resbox.dlx.review.key";

    public static final String COMPLAINT_QUEUE = "resbox.complaint.queue";
    public static final String COMPLAINT_DLQ_QUEUE = "resbox.complaint.dlq.queue";
    public static final String COMPLAINT_ROUTING_KEY = "resbox.complaint.key";
    public static final String COMPLAINT_DLX_ROUTING_KEY = "resbox.dlx.complaint.key";
}
