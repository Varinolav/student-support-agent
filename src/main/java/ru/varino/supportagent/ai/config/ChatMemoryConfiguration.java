package ru.varino.supportagent.ai.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.TokenWindowChatMemory;
import dev.langchain4j.model.TokenCountEstimator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryConfiguration {
    private static final int MAX_MEMORY_TOKENS = 4_000;
    @Bean
    public ChatMemoryProvider chatMemoryProvider(TokenCountEstimator tokenCountEstimator) {
        return memoryId -> TokenWindowChatMemory.builder()
                .id(memoryId)
                .maxTokens(MAX_MEMORY_TOKENS, tokenCountEstimator)
                .build();
    }


}
