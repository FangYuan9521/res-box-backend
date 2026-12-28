package com.resbox.audit.task;


import com.resbox.audit.entity.BanWord;
import com.resbox.audit.mapper.BanWordMapper;
import com.resbox.common.utils.TrieUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BanWordSyncTask {
    private final BanWordMapper banWordMapper;
    private final TrieUtil trieUtil;


    @Scheduled(cron = "0 0 0 * * ?")
    public void refreshAC() {
        List<String> wordList = banWordMapper.selectList(null)
                .stream()
                .map(BanWord::getWord)
                .toList();
        if (!wordList.isEmpty()) {
            trieUtil.buildTrie(wordList);
        }
    }
}
