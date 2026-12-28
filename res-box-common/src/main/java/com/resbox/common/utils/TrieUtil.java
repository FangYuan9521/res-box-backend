package com.resbox.common.utils;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;
import org.springframework.stereotype.Component;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class TrieUtil {
    // 全局原子引用，Spring单例，全局共用
    private static final AtomicReference<Trie> trieRef = new AtomicReference<>();

    public void buildTrie(List<String> banWordList) {
        // 1. 创建TrieBuild，动态更新Trie
        Trie.TrieBuilder builder = Trie.builder()
                .ignoreCase();
        // 2. 从违禁词参数里添加违禁词
        for (String word : banWordList) {
            if (word != null && !word.isBlank()) {
                builder.addKeyword(word.trim());
            }
        }
        // 3. 更新AC机
        Trie newTrie = builder.build();
        trieRef.set(newTrie);
    }

    public static boolean containsBanWord(String text) {
        // 1. 获取AC机里的词语，如果没有，返回
        Trie trie = trieRef.get();
        if (trie == null || text == null) return false;
        // 2. 检查词语是否属于违禁词
        Collection<Emit> emits = trie.parseText(text);
        return !emits.isEmpty();
    }

}
