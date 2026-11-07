package com.resboxinteraction.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxinteraction.entity.Complaint;
import com.resboxinteraction.mapper.ComplaintMapper;
import dto.ReviewMessageDTO;
import interaction.vo.ComplaintVO;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.stereotype.Service;
import interaction.service.ComplaintService;
import result.PageResult;

import java.util.List;
import java.util.UUID;

import static com.resboxcommon.constant.RabbitMQConstant.*;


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
        reviewMessageDTO.setId(UUID.randomUUID().toString());
        reviewMessageDTO.setTargetId(targetId);
        reviewMessageDTO.setType(type);
        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO,new CorrelationData(UUID.randomUUID().toString()));
    }

    @Override
    public PageResult<ComplaintVO> getComplaintList(Integer pageSize, Integer pageNum) {
        Page<Complaint> page = new Page<>(pageNum, pageSize);
        IPage<Complaint> iPage = complaintMapper.getComplaintList(page);

        List<ComplaintVO> list = iPage.getRecords().stream().map(e -> {
            ComplaintVO complaintVO = new ComplaintVO();
            complaintVO.setId(e.getId());
            complaintVO.setUserId(e.getUserId());
            complaintVO.setTargetId(e.getTargetId());
            complaintVO.setType(e.getType());
            complaintVO.setCreateAt(e.getCreateAt());
            complaintVO.setStatus(e.getStatus());
            return complaintVO;
        }).toList();

        return new PageResult<>(list, iPage.getTotal(), iPage.getCurrent(), iPage.getSize(), iPage.getPages());
    }

    @Override
    public void changeComplaint(String complaintId, Integer status) {
        Complaint complaint = complaintMapper.selectById(complaintId);

        complaint.setStatus(status);

        complaintMapper.updateById(complaint);

        if(status == 1){
            rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, COMPLAINT_ROUTING_KEY, complaint, new CorrelationData(UUID.randomUUID().toString()));
        }

    }
}
