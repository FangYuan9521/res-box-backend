package com.resbox.interaction.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.common.exception.BusinessException;
import com.resbox.interaction.entity.Complaint;
import com.resbox.interaction.mapper.ComplaintMapper;
import com.resbox.api.dto.ReviewMessageDTO;
import com.resbox.api.interaction.vo.ComplaintVO;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.stereotype.Service;
import com.resbox.api.interaction.service.ComplaintService;
import com.resbox.api.result.PageResult;

import java.util.List;
import java.util.UUID;

import static com.resbox.common.constant.RabbitMQConstant.*;


@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {
    private final ComplaintMapper complaintMapper;

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void addComplaint(String userId, String targetId, Integer type) {
        if(type == null || type < 1 || type > 3){
            throw new BusinessException("投诉类型错误");
        }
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
        if(complaint == null){
            throw new BusinessException("投诉不存在");
        }

        complaint.setStatus(status);

        complaintMapper.updateById(complaint);

        if(status == 1){
            // 消费端按 ReviewMessageDTO 解析，不能直接投递 Complaint 实体
            ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
            reviewMessageDTO.setId(UUID.randomUUID().toString());
            reviewMessageDTO.setTargetId(complaint.getTargetId());
            reviewMessageDTO.setUserId(complaint.getUserId());
            reviewMessageDTO.setType(complaint.getType());
            rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, COMPLAINT_ROUTING_KEY, reviewMessageDTO, new CorrelationData(UUID.randomUUID().toString()));
        }

    }
}
