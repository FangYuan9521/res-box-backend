package com.resbox.audit.impl;

import com.resbox.api.audit.service.AiReviewService;
import com.resbox.api.audit.vo.AiReviewVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resbox.audit.entity.AiReview;
import com.resbox.audit.mapper.AiReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.resbox.api.result.PageResult;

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
