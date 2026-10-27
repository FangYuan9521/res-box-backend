package com.resboxaudit.impl;

import audit.service.AiReviewService;
import audit.vo.AiReviewVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxaudit.entity.AiReview;
import com.resboxaudit.mapper.AiReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import result.PageResult;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiReviewServiceImpl implements AiReviewService {
    private final AiReviewMapper aiReviewMapper;

    @Override
    public PageResult<AiReviewVO> getAiReviewList(int pageNum, int pageSize) {
        Page<AiReview> page = new Page<>(pageNum, pageSize);
        IPage<AiReview> aiReviewIPage = aiReviewMapper.selectPage(page, null);

        List<AiReviewVO> list = aiReviewIPage.getRecords().stream().map(e -> {
            AiReviewVO aiReviewVO = new AiReviewVO();
            aiReviewVO.setId(e.getId());
            aiReviewVO.setTargetId(e.getTargetId());
            aiReviewVO.setType(e.getType());
            aiReviewVO.setAiRes(e.getAiRes());
            aiReviewVO.setContent(e.getContent());
            aiReviewVO.setCreateAt(e.getCreateAt());
            return aiReviewVO;
        }).toList();

        return new PageResult<>(list, aiReviewIPage.getTotal(), aiReviewIPage.getCurrent(), aiReviewIPage.getSize(), aiReviewIPage.getPages());
    }
}
