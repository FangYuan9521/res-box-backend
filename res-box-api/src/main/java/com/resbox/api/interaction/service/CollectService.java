package com.resbox.api.interaction.service;

import com.resbox.api.interaction.vo.CollectVO;
import com.resbox.api.result.PageResult;

public interface CollectService {
    PageResult<CollectVO> pageCollect(String userId, Integer pageSize, Integer pageNum);

    void addCollect(String userId, String resId);

    Boolean isCollect(String userId, String resId);
}
