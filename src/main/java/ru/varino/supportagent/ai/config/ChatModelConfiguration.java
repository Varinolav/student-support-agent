package ru.varino.supportagent.ai.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Configuration
@EnableConfigurationProperties(ChatModelConfiguration.OllamaProperties.class)
public class ChatModelConfiguration {

    @Bean
    public ChatModel chatModel(OllamaProperties properties) {
        return OllamaChatModel.builder()
                .baseUrl(properties.baseUrl())
                .modelName(properties.chatModel())
                .temperature(properties.temperature())
                .build();
    }

    @Validated
    @ConfigurationProperties(prefix = "ollama")
    public record OllamaProperties(
            @NotBlank String baseUrl,
            @NotBlank String chatModel,
            @NotNull Double temperature
    ) {
    }
}