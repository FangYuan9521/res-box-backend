package interaction.service;

import interaction.vo.ComplaintVO;
import result.PageResult;

public interface ComplaintService {
    void addComplaint(String userId, String targetId, Integer type);

    PageResult<ComplaintVO> getComplaintList(Integer pageSize, Integer pageNum);

    void changeComplaint(String complaintId, Integer status);
}
