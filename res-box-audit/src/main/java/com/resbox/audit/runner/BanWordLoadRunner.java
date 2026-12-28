package com.resbox.audit.runner;

import com.resbox.audit.entity.BanWord;
import com.resbox.audit.mapper.BanWordMapper;
import com.resbox.common.utils.TrieUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class BanWordLoadRunner implements ApplicationRunner {

    private final BanWordMapper banWordMapper;
    private final TrieUtil trieUtil;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("===== 开始加载违禁词，构建AC自动机 =====");
        // 查询全部违禁词
        List<BanWord> banWordEntities = banWordMapper.selectList(null);
        // 提取word字符串集合
        List<String> wordList = banWordEntities.stream()
                .map(BanWord::getWord)
                .filter(w -> w != null && !w.isBlank())
                .collect(Collectors.toList());

        trieUtil.buildTrie(wordList);
        log.info("===== AC自动机构建完成，加载违禁词数量：{} =====", wordList.size());
    }
}
