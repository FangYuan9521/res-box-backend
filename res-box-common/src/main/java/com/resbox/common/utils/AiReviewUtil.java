package com.resbox.common.utils;

import com.resbox.common.exception.BusinessException;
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

import static com.resbox.common.constant.RedisConstant.AI_WINDOW_KEY;

@RequiredArgsConstructor
@Component
public class AiReviewUtil {
    private final ChatModel chatModel;


    @Retryable(value = {RateLimitException.class})
    public List<String> getBanWord(String content) {
        SystemMessage systemMessage = SystemMessage.systemMessage("任务：审核用户昵称。\n" +
                "规则：\n" +
                "1. 昵称包含色情、暴力、辱骂、涉政、广告、引流、违法违规，直接输出包含的违禁词，多个用英文逗号分隔\n" +
                "2. 昵称正常合规，什么都不要输出（空文本）\n" +
                "3. 违禁词必须是昵称内包含的，不能虚构\n" +
                "4. 违规昵称必须是严格违法，不严格违法算作通过\n" +
                "要求：严格按照要求输出，不要额外文字、不要数字、不要解释，合规返回空，违规只输出违禁词，多个逗号分隔");
        UserMessage userMessage = UserMessage.from("昵称：" + content);

        int retryCount = 0;
        while(!RedisUtil.slideWindowLimit(AI_WINDOW_KEY) && retryCount < 3){
            retryCount++;
            try {
                Thread.sleep(1000L * retryCount);
            } catch (InterruptedException e) {
                throw new BusinessException("系统繁忙，请稍后再试");
            }
        }
        if (!RedisUtil.slideWindowLimit(AI_WINDOW_KEY)) {
            throw new BusinessException("AI本地限流等待失败");
        }

        String raw = chatModel.chat(systemMessage, userMessage).aiMessage().text();
        if(raw == null){
            return new ArrayList<>();
        }
        String res = raw.trim();

        if (res.isBlank()) {
            return new ArrayList<>();
        }

        return Arrays.stream(res.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }
}
