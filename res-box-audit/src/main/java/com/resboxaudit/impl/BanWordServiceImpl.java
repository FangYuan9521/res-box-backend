package com.resboxaudit.impl;

import audit.service.BanWordService;
import com.resboxaudit.entity.BanWord;
import com.resboxaudit.mapper.BanWordMapper;
import com.resboxcommon.exception.BusinessException;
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
        banWordMapper.insertBatchIGNORE(banWords);
    }

    @Override
    public void addBanWordFile(List<MultipartFile> files) {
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
        banWordMapper.insertBatchIGNORE(distinctWords);
    }



}
