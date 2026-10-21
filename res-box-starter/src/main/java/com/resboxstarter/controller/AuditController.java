package com.resboxstarter.controller;

import audit.service.BanWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import result.Result;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/audit")
public class AuditController {
    private final BanWordService banWordService;

    @PostMapping("/banWord/add/string")
    public Result<?> addBanWordString(@RequestHeader("Authorization") String token, @RequestParam List<String> banWords) {
        banWordService.addBanWordString(banWords);
        return Result.success();
    }

    @PostMapping("/banWord/add/file")
    public Result<?> addBanWordFile(@RequestHeader("Authorization") String token, List<MultipartFile> files) {
        banWordService.addBanWordFile(files);
        return Result.success();
    }

}
