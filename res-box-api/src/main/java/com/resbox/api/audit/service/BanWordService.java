package com.resbox.api.audit.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;


public interface BanWordService {
    void addBanWordString(List<String> banWords);

    void addBanWordFile(List<MultipartFile> files);
}
