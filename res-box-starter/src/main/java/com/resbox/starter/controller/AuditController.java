package com.resbox.starter.controller;

import com.resbox.api.audit.service.AiReviewService;
import com.resbox.api.audit.service.BanWordService;
import com.resbox.common.face.NeedAdmin;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.resbox.api.result.Result;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/audit")
public class AuditController {
    private final BanWordService banWordService;
    private final AiReviewService aiReviewService;

    @PostMapping("/banWord/add/string")
    @NeedAdmin
    public Result<?> addBanWordString(@RequestParam List<String> banWords) {
        banWordService.addBanWordString(banWords);
        return Result.success();
    }

    @PostMapping("/banWord/add/file")
    @NeedAdmin
    public Result<?> addBanWordFile(List<MultipartFile> files) {
        banWordService.addBanWordFile(files);
        return Result.success();
    }

    @GetMapping("/aiReview/list")
    @NeedAdmin
    public Result<?> getAiReviewList(
            @RequestParam(required = false, defaultValue = "1") int pageNum,
            @RequestParam(required = false, defaultValue = "10") int pageSize
    ) {
        return Result.success(aiReviewService.getAiReviewList(pageNum, pageSize));
    }

}
