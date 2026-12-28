package com.resbox.api.resource.service;


import com.resbox.api.resource.dto.ResourceDTO;
import com.resbox.api.resource.vo.ResourceVO;
import com.resbox.api.result.PageResult;

import java.util.List;

public interface ResourceService {
    PageResult<ResourceVO> list(Integer pageSize, Integer pageNum, String input, String categoryId, Integer sortType);

    ResourceVO getById(String resId);

    void addResource(ResourceDTO resourceDTO);

    List<ResourceVO> listByIds(List<String> resIds);

    void banResource(String targetId);

    void addView(String resId);

    void addStar(String resId);

    void deductStar(String resId);

    void changeStatus(String resId);

    void updateResource(ResourceDTO resourceDTO);

    PageResult<ResourceVO> listAdmin(Integer pageSize, Integer pageNum, String input, String categoryId, Integer sortType);
}
