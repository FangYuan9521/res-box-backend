package com.resboxinteraction.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxinteraction.entity.History;
import com.resboxinteraction.mapper.HistoryMapper;
import interaction.service.HistoryService;
import interaction.vo.HistoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import resource.service.ResourceService;
import result.PageResult;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {
    private final HistoryMapper historyMapper;

    private final ResourceService resourceService;

    private HistoryVO toHistoryVO(History history) {
        HistoryVO historyVO = new HistoryVO();
        historyVO.setId(history.getId());
        historyVO.setUserId(history.getUserId());
        historyVO.setResId(history.getResId());
        historyVO.setCreateAt(history.getCreateAt());
        return historyVO;
    }

    @Override
    public PageResult<HistoryVO> pageHistory(String userId, Integer pageSize, Integer pageNum) {
        Page<History> page = new Page<>(pageNum, pageSize);

        IPage<History> historyIPage = historyMapper.pageList(page, userId);

        List<HistoryVO> list = historyIPage.getRecords().stream().map(this::toHistoryVO).toList();

        return new PageResult<>(list, historyIPage.getTotal(), historyIPage.getCurrent(), historyIPage.getSize(), historyIPage.getPages());
    }


    @Override
    public void addHistory(String userId, String resId) {
        History history = historyMapper.selectByResIdAndUserId(userId, resId);
        if (history == null){
            history = new History();
            history.setUserId(userId);
            history.setResId(resId);
            historyMapper.insert(history);

            resourceService.addView(resId);
        }else{
            history.setUpdateAt(LocalDateTime.now());
            historyMapper.updateById(history);
        }
    }
}
