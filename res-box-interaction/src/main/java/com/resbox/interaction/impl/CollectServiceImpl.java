package com.resbox.interaction.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.interaction.entity.Collect;
import com.resbox.interaction.mapper.CollectMapper;
import com.resbox.api.interaction.service.CollectService;
import com.resbox.api.interaction.vo.CollectVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.resbox.api.resource.service.ResourceService;
import com.resbox.api.result.PageResult;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CollectServiceImpl implements CollectService {
    private final CollectMapper collectMapper;

    private final ResourceService resourceService;

    private CollectVO toCollectVO(Collect collect) {
        CollectVO collectVO = new CollectVO();
        collectVO.setId(collect.getId());
        collectVO.setUserId(collect.getUserId());
        collectVO.setResId(collect.getResId());
        collectVO.setStatus(collect.getStatus());
        collectVO.setCreateAt(collect.getCreateAt());

        return collectVO;
    }

    @Override
    public PageResult<CollectVO> pageCollect(String userId, Integer pageSize, Integer pageNum) {
        Page<Collect> page = new Page<>(pageNum, pageSize);

        IPage<Collect> collectVOIPage = collectMapper.pageCollect(userId, page);

        List<CollectVO> list = collectVOIPage.getRecords().stream().map(this::toCollectVO).toList();

        return new PageResult<>(list, collectVOIPage.getTotal(), collectVOIPage.getCurrent(), collectVOIPage.getSize(), collectVOIPage.getPages());
    }

    @Override
    public void addCollect(String userId, String resId) {
        Collect collect = collectMapper.isCollect(userId, resId);

        if (collect == null) {
            collect = new Collect();
            collect.setUserId(userId);
            collect.setResId(resId);
            collectMapper.insert(collect);

            resourceService.addStar(resId);
        }else if(collect.getStatus() == 1){
            collect.setStatus(0);
            collectMapper.updateById(collect);

            resourceService.deductStar(resId);
        }else{
            collect.setStatus(1);
            collectMapper.updateById(collect);

            resourceService.addStar(resId);
        }
    }

    @Override
    public Boolean isCollect(String userId, String resId) {
        Collect collect = collectMapper.isCollect(userId, resId);
        if (collect != null) {
            return collect.getStatus() == 1;
        }
        return false;
    }
}
