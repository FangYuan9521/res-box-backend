package com.resbox.api.interaction.service;

import com.resbox.api.interaction.vo.ComplaintVO;
import com.resbox.api.result.PageResult;

public interface ComplaintService {
    void addComplaint(String userId, String targetId, Integer type);

    PageResult<ComplaintVO> getComplaintList(Integer pageSize, Integer pageNum);

    void changeComplaint(String complaintId, Integer status);
}
