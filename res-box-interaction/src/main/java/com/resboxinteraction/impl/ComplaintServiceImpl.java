package com.resboxinteraction.impl;


import com.resboxinteraction.entity.Complaint;
import com.resboxinteraction.mapper.ComplaintMapper;
import dto.ReviewMessageDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import interaction.service.ComplaintService;
import user.service.UserService;

import static com.resboxcommon.CONST.RabbitMQConst.DIRECT_EXCHANGE;
import static com.resboxcommon.CONST.RabbitMQConst.REVIEW_ROUTING_KEY;


@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {
    private final ComplaintMapper complaintMapper;

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void addComplaint(String userId, String targetId, Integer type) {
        Complaint complaint = new Complaint();
        complaint.setUserId(userId);
        complaint.setTargetId(targetId);
        complaint.setType(type);
        complaintMapper.insert(complaint);

        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setTargetId(targetId);
        reviewMessageDTO.setType(type);
        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO);
    }
}
