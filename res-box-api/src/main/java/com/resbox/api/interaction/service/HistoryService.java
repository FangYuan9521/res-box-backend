package com.resbox.api.interaction.service;

import com.resbox.api.interaction.vo.HistoryVO;
import com.resbox.api.result.PageResult;

public interface HistoryService {
    PageResult<HistoryVO> pageHistory(String userId, Integer pageSize, Integer pageNum);

    void addHistory(String userId, String resId);

    void addView(String ip,String resId);
}
