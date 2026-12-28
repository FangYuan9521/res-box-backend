package com.resbox.api.audit.service;

import com.resbox.api.audit.vo.AiReviewVO;
import com.resbox.api.result.PageResult;

public interface AiReviewService {
    PageResult<AiReviewVO> getAiReviewList(int pageNum, int pageSize);
}
