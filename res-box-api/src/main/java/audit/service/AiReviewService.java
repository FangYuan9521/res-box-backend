package audit.service;

import audit.vo.AiReviewVO;
import result.PageResult;

public interface AiReviewService {
    PageResult<AiReviewVO> getAiReviewList(int pageNum, int pageSize);
}
