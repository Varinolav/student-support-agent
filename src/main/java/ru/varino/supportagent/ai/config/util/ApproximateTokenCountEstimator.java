package ru.varino.supportagent.ai.config.util;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.TokenCountEstimator;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
final class ApproximateTokenCountEstimator implements TokenCountEstimator {
    private static final int CHARACTERS_PER_TOKEN = 4;

    @Override
    public int estimateTokenCountInText(String text) {
        return text == null || text.isBlank()
                ? 0
                : (text.length() + CHARACTERS_PER_TOKEN - 1) / CHARACTERS_PER_TOKEN;
    }

    @Override
    public int estimateTokenCountInMessage(ChatMessage message) {
        return estimateTokenCountInText(message.toString());
    }

    @Override
    public int estimateTokenCountInMessages(Iterable<ChatMessage> messages) {
        int total = 0;
        for (ChatMessage message : messages) {
            total += estimateTokenCountInMessage(message);
        }
        return total;
    }
}