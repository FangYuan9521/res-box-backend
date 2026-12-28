package com.resbox.audit.impl;

import com.resbox.api.audit.service.BanWordService;
import com.resbox.audit.entity.BanWord;
import com.resbox.audit.mapper.BanWordMapper;
import com.resbox.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BanWordServiceImpl implements BanWordService {
    private final BanWordMapper banWordMapper;
    @Override
    public void addBanWordString(List<String> banWords) {
        if (banWords == null || banWords.isEmpty()) {
            return;
        }
        banWordMapper.insertBatchIGNORE(banWords);
    }

    @Override
    public void addBanWordFile(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        List<String> allWords = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                byte[] bytes = file.getBytes();
                String content = new String(bytes, StandardCharsets.UTF_8);
                List<String> words = Arrays.stream(content.split("\\R"))
                        .map(String::trim)
                        .filter(line -> !line.isBlank())
                        .toList();
                allWords.addAll(words);
            } catch (IOException e) {
                throw new BusinessException("读取违禁词文件失败：" + e.getMessage());
            }
        }
        // 去重
        List<String> distinctWords = allWords.stream().distinct().toList();
        if (distinctWords.isEmpty()) {
            throw new BusinessException("文件中没有有效的违禁词");
        }
        banWordMapper.insertBatchIGNORE(distinctWords);
    }



}
