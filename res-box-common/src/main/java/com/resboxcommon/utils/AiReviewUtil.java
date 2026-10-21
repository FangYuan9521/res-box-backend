package com.resboxcommon.utils;

import com.resboxcommon.exception.BusinessException;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RequiredArgsConstructor
@Component
public class AiReviewUtil {
    private final ChatModel chatModel;

    @Retryable(value = {Exception.class})
    public List<String> getBanWord(String content) {
        SystemMessage systemMessage = SystemMessage.systemMessage("任务：审核用户昵称。\n" +
                "规则：\n" +
                "1. 昵称包含色情、暴力、辱骂、涉政、广告、引流、违法违规，输出 1（不通过）\n" +
                "2. 昵称正常合规，输出 0（通过）\n" +
                "3. 如果昵称违规，在数字后面添加违禁词（可有多个违禁词,违禁词必须是昵称内包含的，不能虚构），例如（1:违禁词1,违禁词2）\n" +
                "4. 违规昵称必须是严格违法，不严格违法算作通过\n" +
                "要求：**严格按照要求输出，不要额外文字，违禁词必须是昵称内包含的，不能虚构**");
        UserMessage userMessage = UserMessage.from("昵称：" + content);

        String res = "";
        try {
            String raw = chatModel.chat(systemMessage, userMessage).aiMessage().text();
            res = raw.trim();
            if (!res.startsWith("0") && !res.startsWith("1")) {
                throw new BusinessException("AI审核返回格式异常");
            }

            if (res.startsWith("1")) {
                String[] split = res.split(":", 2);
                List<String> wordList = new ArrayList<>();
                if (split.length >= 2) {
                    String wordStr = split[1].trim();
                    if (!wordStr.isBlank()) {
                        wordList = Arrays.stream(wordStr.split(","))
                                .map(String::trim)
                                .filter(s -> !s.isBlank())
                                .toList();
                    }
                }
                return wordList;
            }
            return new ArrayList<>();
        } catch (RateLimitException e) {
            // 阿里云模型QPS超限
            throw new BusinessException("内容审核服务繁忙，请稍后重试");
        }
    }
}
