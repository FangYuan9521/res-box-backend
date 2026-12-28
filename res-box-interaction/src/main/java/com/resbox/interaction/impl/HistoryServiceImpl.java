package com.resbox.interaction.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.interaction.entity.History;
import com.resbox.interaction.mapper.HistoryMapper;
import com.resbox.api.interaction.service.HistoryService;
import com.resbox.api.interaction.vo.HistoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.resbox.api.resource.service.ResourceService;
import com.resbox.api.result.PageResult;

import java.time.LocalDateTime;
import java.util.List;

import static com.resbox.common.constant.RedisConstant.VIEW_KEY;
import static com.resbox.common.constant.RedisConstant.VIEW_TTL_SECONDS;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {
    private final HistoryMapper historyMapper;

    private final ResourceService resourceService;

    private final StringRedisTemplate redisTemplate;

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
    @Async
    public void addHistory(String userId, String resId) {
        History history = historyMapper.selectByResIdAndUserId(userId, resId);
        if (history == null){
            history = new History();
            history.setUserId(userId);
            history.setResId(resId);
            historyMapper.insert(history);

        }else{
            history.setUpdateAt(LocalDateTime.now());
            historyMapper.updateById(history);
        }
    }

    @Override
    @Async
    public void addView(String ip,String resId) {
        if(redisTemplate.hasKey(VIEW_KEY+resId + ":" +ip)){
            return;
        }

        resourceService.addView(resId);

        redisTemplate.opsForValue().set(VIEW_KEY+resId + ":" +ip, "1" , Expiration.seconds(VIEW_TTL_SECONDS));
    }
}
