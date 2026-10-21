package com.resboxcommon.utils;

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
        Trie.TrieBuilder builder = Trie.builder()
                .ignoreCase();
        for (String word : banWordList) {
            if (word != null && !word.isBlank()) {
                builder.addKeyword(word.trim());
            }
        }
        Trie newTrie = builder.build();
        trieRef.set(newTrie);
    }

    public static boolean containsBanWord(String text) {
        Trie trie = trieRef.get();
        if (trie == null || text == null) return false;
        Collection<Emit> emits = trie.parseText(text);
        return !emits.isEmpty();
    }

}
