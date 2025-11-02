package com.storycraft.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.theokanning.openai.completion.chat.ChatCompletionRequest;
import com.theokanning.openai.completion.chat.ChatCompletionResult;
import com.theokanning.openai.completion.chat.ChatMessage;
import com.theokanning.openai.service.OpenAiService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Retrofit;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * DeepSeek LLM Service
 * Provides chat functionality using DeepSeek API
 */
@Slf4j
@Service
public class DeepSeekService {

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.base-url}")
    private String baseUrl;

    @Value("${deepseek.model}")
    private String model;

    @Value("${deepseek.timeout:60}")
    private Integer timeout;

    private OpenAiService openAiService;

    @Autowired
    private LlmCallRecordService llmCallRecordService;

    @PostConstruct
    public void init() {
        log.info("Initializing DeepSeek Service with base URL: {}", baseUrl);

        ObjectMapper mapper = OpenAiService.defaultObjectMapper();
        OkHttpClient client = OpenAiService.defaultClient(apiKey, Duration.ofSeconds(timeout))
                .newBuilder()
                .build();

        Retrofit retrofit = OpenAiService.defaultRetrofit(client, mapper)
                .newBuilder()
                .baseUrl(baseUrl)
                .build();

        this.openAiService = new OpenAiService(retrofit.create(com.theokanning.openai.client.OpenAiApi.class));
    }

    /**
     * Send a chat message and get a normal response (non-streaming)
     *
     * @param messages List of chat messages (role: "user", "assistant", "system")
     * @return Complete response content
     */
    public String chat(List<ChatMessage> messages) {
        long startTime = System.currentTimeMillis();
        String requestContent = buildRequestContent(messages);

        try {
            log.debug("Sending chat request with {} messages", messages.size());

            ChatCompletionRequest request = ChatCompletionRequest.builder()
                    .model(model)
                    .messages(messages)
                    .build();

            ChatCompletionResult result = openAiService.createChatCompletion(request);

            String content = result.getChoices().get(0).getMessage().getContent();
            long endTime = System.currentTimeMillis();
            long durationMs = endTime - startTime;

            log.debug("Received response with {} tokens", result.getUsage().getTotalTokens());

            // 记录LLM调用成功
            try {
                Long inputTokens = result.getUsage() != null ? result.getUsage().getPromptTokens() : null;
                Long outputTokens = result.getUsage() != null ? result.getUsage().getCompletionTokens() : null;

                llmCallRecordService.recordSuccess(
                        null,  // userId - 从上层传入或从上下文获取
                        null,  // seriesId
                        null,  // episodeId
                        null,  // sceneId
                        null,  // storyboardId
                        model,
                        truncateContent(requestContent, 5000),
                        truncateContent(content, 5000),
                        null,  // responseFileId
                        durationMs,
                        inputTokens,
                        outputTokens,
                        calculateCost(inputTokens, outputTokens),
                        "DeepSeekService"
                );
            } catch (Exception e) {
                log.warn("记录LLM调用失败", e);
            }

            return content;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long durationMs = endTime - startTime;

            log.error("Error calling DeepSeek API", e);

            // 记录LLM调用失败
            try {
                llmCallRecordService.recordFailure(
                        null,  // userId
                        null,  // seriesId
                        null,  // episodeId
                        null,  // sceneId
                        null,  // storyboardId
                        model,
                        truncateContent(requestContent, 5000),
                        e.getMessage(),
                        durationMs,
                        "DeepSeekService"
                );
            } catch (Exception ex) {
                log.warn("记录LLM调用失败", ex);
            }

            throw new RuntimeException("Failed to get response from DeepSeek: " + e.getMessage(), e);
        }
    }

    /**
     * Send a chat message and get a streaming response
     * Returns complete content (streaming is collected internally)
     *
     * @param messages List of chat messages (role: "user", "assistant", "system")
     * @return Complete response content
     */
    public String chatStream(List<ChatMessage> messages) {
        long startTime = System.currentTimeMillis();
        String requestContent = buildRequestContent(messages);

        try {
            log.debug("Sending streaming chat request with {} messages", messages.size());

            ChatCompletionRequest request = ChatCompletionRequest.builder()
                    .model(model)
                    .messages(messages)
                    .stream(true)
                    .build();

            StringBuilder result = new StringBuilder();

            openAiService.streamChatCompletion(request)
                    .doOnError(e -> log.error("Streaming error", e))
                    .blockingForEach(chunk -> {
                        if (chunk.getChoices() != null && !chunk.getChoices().isEmpty()) {
                            ChatMessage delta = chunk.getChoices().get(0).getMessage();
                            if (delta.getContent() != null) {
                                result.append(delta.getContent());
                            }
                        }
                    });

            String content = result.toString();
            long endTime = System.currentTimeMillis();
            long durationMs = endTime - startTime;

            // 记录LLM调用成功 (流式调用无法获取精确token数)
            try {
                llmCallRecordService.recordSuccess(
                        null,  // userId
                        null,  // seriesId
                        null,  // episodeId
                        null,  // sceneId
                        null,  // storyboardId
                        model,
                        truncateContent(requestContent, 5000),
                        truncateContent(content, 5000),
                        null,  // responseFileId
                        durationMs,
                        null,  // inputTokens - streaming无法获取
                        null,  // outputTokens - streaming无法获取
                        null,  // totalCost
                        "DeepSeekService-Stream"
                );
            } catch (Exception e) {
                log.warn("记录LLM调用失败", e);
            }

            return content;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long durationMs = endTime - startTime;

            log.error("Error calling DeepSeek streaming API", e);

            // 记录LLM调用失败
            try {
                llmCallRecordService.recordFailure(
                        null,  // userId
                        null,  // seriesId
                        null,  // episodeId
                        null,  // sceneId
                        null,  // storyboardId
                        model,
                        truncateContent(requestContent, 5000),
                        e.getMessage(),
                        durationMs,
                        "DeepSeekService-Stream"
                );
            } catch (Exception ex) {
                log.warn("记录LLM调用失败", ex);
            }

            throw new RuntimeException("Failed to get streaming response from DeepSeek: " + e.getMessage(), e);
        }
    }

    /**
     * Send a chat message and get a streaming response with callback
     * Callback is invoked for each chunk received
     *
     * @param messages List of chat messages
     * @param onChunk  Callback function for each chunk
     */
    public void chatStreamWithCallback(List<ChatMessage> messages, Consumer<String> onChunk) {
        try {
            log.debug("Sending streaming chat request with callback, {} messages", messages.size());

            ChatCompletionRequest request = ChatCompletionRequest.builder()
                    .model(model)
                    .messages(messages)
                    .stream(true)
                    .build();

            openAiService.streamChatCompletion(request)
                    .doOnError(e -> log.error("Streaming error", e))
                    .blockingForEach(chunk -> {
                        if (chunk.getChoices() != null && !chunk.getChoices().isEmpty()) {
                            ChatMessage delta = chunk.getChoices().get(0).getMessage();
                            if (delta.getContent() != null && !delta.getContent().isEmpty()) {
                                onChunk.accept(delta.getContent());
                            }
                        }
                    });

        } catch (Exception e) {
            log.error("Error calling DeepSeek streaming API with callback", e);
            throw new RuntimeException("Failed to get streaming response from DeepSeek: " + e.getMessage(), e);
        }
    }

    /**
     * Simple convenience method for single user message with callback
     *
     * @param userMessage User's message content
     * @param onChunk     Callback function for each chunk
     */
    public void chatStreamWithCallback(String userMessage, Consumer<String> onChunk) {
        ChatMessage message = new ChatMessage("user", userMessage);
        chatStreamWithCallback(List.of(message), onChunk);
    }

    /**
     * Simple convenience method for single user message
     *
     * @param userMessage User's message content
     * @return Response content
     */
    public String chat(String userMessage) {
        ChatMessage message = new ChatMessage("user", userMessage);
        return chat(List.of(message));
    }

    /**
     * Simple convenience method for single user message with streaming
     *
     * @param userMessage User's message content
     * @return Complete response content
     */
    public String chatStream(String userMessage) {
        ChatMessage message = new ChatMessage("user", userMessage);
        return chatStream(List.of(message));
    }

    /**
     * 构建请求内容摘要
     */
    private String buildRequestContent(List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : messages) {
            sb.append("[").append(msg.getRole()).append("] ");
            sb.append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 截断内容到指定长度
     */
    private String truncateContent(String content, int maxLength) {
        if (content == null) {
            return null;
        }
        if (content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "...[truncated]";
    }

    /**
     * 计算调用成本（简化版本，实际需要根据模型定价）
     * DeepSeek 价格: 输入 $0.14/M tokens, 输出 $0.28/M tokens
     */
    private BigDecimal calculateCost(Long inputTokens, Long outputTokens) {
        if (inputTokens == null || outputTokens == null) {
            return null;
        }

        double inputCost = inputTokens * 0.14 / 1_000_000.0;
        double outputCost = outputTokens * 0.28 / 1_000_000.0;
        double totalCost = inputCost + outputCost;

        return BigDecimal.valueOf(totalCost);
    }

    @PreDestroy
    public void destroy() {
        log.info("DeepSeek Service shutting down");
    }
}
