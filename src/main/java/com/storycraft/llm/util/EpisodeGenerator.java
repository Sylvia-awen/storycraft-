package com.storycraft.llm.util;

import cn.hutool.core.collection.CollectionUtil;
import com.storycraft.llm.dto.EpisodeGenerationRequest;
import com.storycraft.llm.dto.EpisodeGenerationResponse;
import com.storycraft.llm.strategy.LLMStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Episode Generator Utility Class
 * Uses strategy pattern to support multiple LLM providers
 */
@Slf4j
@Component
public class EpisodeGenerator {

    private final List<LLMStrategy> strategies;
    private Map<String, LLMStrategy> strategyMap;

    @Value("${llm.default-provider:deepseek}")
    private String defaultProvider;

    @Value("${llm.generation.timeout-minutes:10}")
    private int timeoutMinutes;

    public EpisodeGenerator(List<LLMStrategy> strategies) {
        this.strategies = strategies;
    }

    @PostConstruct
    public void init() {
        // Build strategy map from provider name to strategy
        strategyMap = strategies.stream()
                .collect(Collectors.toMap(
                        LLMStrategy::getProviderName,
                        strategy -> strategy
                ));
        log.info("Initialized EpisodeGenerator with {} providers: {}",
                strategyMap.size(), strategyMap.keySet());
    }

    /**
     * Generate episode based on request
     *
     * @param request Episode generation request
     * @return Episode generation response
     */
    public EpisodeGenerationResponse generate(EpisodeGenerationRequest request) {
        try {
            // Determine which provider to use
            String provider = request.getProvider() != null ? request.getProvider() : defaultProvider;
            LLMStrategy strategy = strategyMap.get(provider);

            if (strategy == null) {
                return buildErrorResponse(provider, "Provider not found: " + provider);
            }

            // Build the full prompt
            String fullPrompt = buildPrompt(request);

            // Generate based on streaming preference
            String content;
            boolean streamed = Boolean.TRUE.equals(request.getStreaming());

            if (streamed) {
                content = generateWithStreaming(strategy, fullPrompt);
            } else {
                content = strategy.chat(fullPrompt);
            }

            return EpisodeGenerationResponse.builder()
                    .content(content)
                    .provider(provider)
                    .streamed(streamed)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Error generating episode", e);
            return buildErrorResponse(request.getProvider(), e.getMessage());
        }
    }

    /**
     * Generate episode with simple prompt (uses default provider, non-streaming)
     *
     * @param prompt The prompt
     * @return Generated content
     */
    public EpisodeGenerationResponse generate(String prompt) {
        EpisodeGenerationRequest request = EpisodeGenerationRequest.builder()
                .prompt(prompt)
                .streaming(false)
                .build();

        return generate(request);
    }

    /**
     * 同步生成剧本（可指定提供商）
     *
     * @param prompt   提示词
     * @param provider 提供商名称（可选，null则使用默认提供商）
     * @return 生成的内容
     */
    public String generateSync(String prompt, String provider) {
        log.info("Starting sync episode generation with provider: {}", provider != null ? provider : "default");

        try {
            // 构建请求
            EpisodeGenerationRequest.EpisodeGenerationRequestBuilder builder = EpisodeGenerationRequest.builder()
                    .prompt(prompt)
                    .streaming(false);

            if (provider != null && !provider.isEmpty()) {
                builder.provider(provider);
            }

            EpisodeGenerationRequest request = builder.build();

            // 执行生成
            EpisodeGenerationResponse response = generate(request);
            Boolean success = response.getSuccess();
            if (!success) {
                throw new RuntimeException(response.getError());
            }

            log.info("Episode generation completed successfully");
            return response.getContent();
        } catch (Exception e) {
            log.error("Episode generation failed", e);
            throw new RuntimeException("剧本生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 带超时的执行方法
     */
    private EpisodeGenerationResponse executeWithTimeout(String prompt) throws Exception {
        // 这里可以实现超时控制逻辑
        // 由于 EpisodeGenerationRequest 支持多种生成方式，这里使用简单的同步调用
        return generate(prompt);
    }

    /**
     * Generate episode with streaming (uses default provider)
     *
     * @param prompt The prompt
     * @return Generated content
     */
    public String generateWithStreaming(String prompt) {
        EpisodeGenerationRequest request = EpisodeGenerationRequest.builder()
                .prompt(prompt)
                .streaming(true)
                .build();

        EpisodeGenerationResponse response = generate(request);
        return response.getSuccess() ? response.getContent() : response.getError();
    }

    /**
     * Generate episode with streaming and callback
     *
     * @param prompt  The prompt
     * @param onChunk Callback function for each chunk
     */
    public void generateWithCallback(String prompt, Consumer<String> onChunk) {
        EpisodeGenerationRequest request = EpisodeGenerationRequest.builder()
                .prompt(prompt)
                .build();

        generateWithCallback(request, onChunk);
    }

    /**
     * Generate episode with streaming and callback (full request)
     *
     * @param request Episode generation request
     * @param onChunk Callback function for each chunk
     */
    public void generateWithCallback(EpisodeGenerationRequest request, Consumer<String> onChunk) {
        try {
            String provider = request.getProvider() != null ? request.getProvider() : defaultProvider;
            LLMStrategy strategy = strategyMap.get(provider);

            if (strategy == null) {
                throw new RuntimeException("Provider not found: " + provider);
            }

            String fullPrompt = buildPrompt(request);
            strategy.chatStreamWithCallback(fullPrompt, onChunk);

        } catch (Exception e) {
            log.error("Error generating episode with callback", e);
            throw new RuntimeException("Failed to generate episode: " + e.getMessage(), e);
        }
    }

    /**
     * Get available providers
     *
     * @return List of provider names
     */
    public List<String> getAvailableProviders() {
        return strategyMap.keySet().stream().sorted().collect(Collectors.toList());
    }

    /**
     * Build full prompt from request
     */
    private String buildPrompt(EpisodeGenerationRequest request) {
        StringBuilder sb = new StringBuilder();

        if (request.getContext() != null && !request.getContext().isEmpty()) {
            sb.append("Context: ").append(request.getContext()).append("\n\n");
        }

        sb.append(request.getPrompt());

        return sb.toString();
    }

    /**
     * Generate with streaming and return complete content
     */
    private String generateWithStreaming(LLMStrategy strategy, String prompt) {
        return strategy.chatStream(prompt);
    }

    /**
     * Build error response
     */
    private EpisodeGenerationResponse buildErrorResponse(String provider, String errorMessage) {
        return EpisodeGenerationResponse.builder()
                .provider(provider)
                .error(errorMessage)
                .success(false)
                .build();
    }
}
