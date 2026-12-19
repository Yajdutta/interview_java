package com.interviewer.ai.config;

import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicit OpenAI chat model wiring. The auto-configured client 404s against some
 * OpenAI-compatible gateways (e.g. OpenRouter), so we build the API client directly
 * with a configurable base URL and completions path.
 */
@Configuration
public class ChatModelConfig {

    @Bean
    public OpenAiChatModel openAiChatModel(
            @Value("${openai.base-url}") String baseUrl,
                    @Value("${openai.api-key}") String apiKey,
                    @Value("${openai.completions-path}") String completionsPath,
                    @Value("${openai.chat.model}") String model,
                    @Value("${openai.chat.temperature}") double temperature) {

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .completionsPath(completionsPath)
                .build();

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(model)
                .temperature(temperature)
                .build();

        return OpenAiChatModel.builder().openAiApi(api).defaultOptions(options).build();
    }
}