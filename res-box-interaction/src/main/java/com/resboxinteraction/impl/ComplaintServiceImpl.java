package com.resboxinteraction.impl;


import com.resboxinteraction.entity.Complaint;
import com.resboxinteraction.mapper.ComplaintMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import interaction.service.ComplaintService;


@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {
    private final ComplaintMapper complaintMapper;

    @Override
    public void addComplaint(String userId, String targetId, Integer type) {
        Complaint complaint = new Complaint();
        complaint.setUserId(userId);
        complaint.setTargetId(targetId);
        complaint.setType(type);
        complaintMapper.insert(complaint);
    }
}
