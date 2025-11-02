package com.storycraft.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Gemini LLM Service
 * Provides chat functionality using Google Gemini API
 *
 * @author szzj
 * @date 2025/01/03
 */
@Slf4j
@Service
public class GeminiService {

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.base-url:https://generativelanguage.googleapis.com}")
    private String baseUrl;

    @Value("${gemini.model:gemini-2.0-flash-exp}")
    private String model;

    @Value("${gemini.timeout:60}")
    private Integer timeout;

    private OkHttpClient httpClient;
    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        log.info("Initializing Gemini Service with base URL: {}", baseUrl);

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(timeout))
                .readTimeout(Duration.ofSeconds(timeout))
                .writeTimeout(Duration.ofSeconds(timeout))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    /**
     * Send a chat message and get a normal response (non-streaming)
     * Uses OpenAI-compatible API format (for OneRouter proxy)
     *
     * @param userMessage User's message content
     * @return Complete response content
     */
    public String chat(String userMessage) {
        try {
            log.debug("Sending Gemini chat request via OneRouter");

            // OpenAI-compatible endpoint: /chat/completions
            String url = String.format("%s/chat/completions", baseUrl);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", userMessage
                            )
                    )
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No error body";
                    log.error("Gemini API error: {} - {}", response.code(), errorBody);
                    throw new IOException("Unexpected response code: " + response.code());
                }

                String responseBody = response.body().string();
                Map<String, Object> responseMap = objectMapper.readValue(responseBody, Map.class);

                String content = extractContentFromOpenAI(responseMap);
                log.debug("Received Gemini response");

                return content;
            }
        } catch (Exception e) {
            log.error("Error calling Gemini API", e);
            throw new RuntimeException("Failed to get response from Gemini: " + e.getMessage(), e);
        }
    }

    /**
     * Send a chat message and get a streaming response
     * Returns complete content (streaming is collected internally)
     * Uses OpenAI-compatible API format (for OneRouter proxy)
     *
     * @param userMessage User's message content
     * @return Complete response content
     */
    public String chatStream(String userMessage) {
        try {
            log.debug("Sending Gemini streaming chat request via OneRouter");

            String url = String.format("%s/chat/completions", baseUrl);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", userMessage
                            )
                    ),
                    "stream", true
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                    .build();

            StringBuilder result = new StringBuilder();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No error body";
                    log.error("Gemini streaming API error: {} - {}", response.code(), errorBody);
                    throw new IOException("Unexpected response code: " + response.code());
                }

                String responseBody = response.body().string();
                BufferedReader reader = new BufferedReader(new StringReader(responseBody));
                String line;

                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String jsonData = line.substring(6).trim();
                        if (!jsonData.isEmpty() && !jsonData.equals("[DONE]")) {
                            Map<String, Object> chunk = objectMapper.readValue(jsonData, Map.class);
                            String content = extractContentFromOpenAIStream(chunk);
                            if (content != null && !content.isEmpty()) {
                                result.append(content);
                            }
                        }
                    }
                }
            }

            return result.toString();

        } catch (Exception e) {
            log.error("Error calling Gemini streaming API", e);
            throw new RuntimeException("Failed to get streaming response from Gemini: " + e.getMessage(), e);
        }
    }

    /**
     * Send a chat message and get a streaming response with callback
     * Callback is invoked for each chunk received
     * Uses OpenAI-compatible API format (for OneRouter proxy)
     *
     * @param userMessage User's message content
     * @param onChunk     Callback function for each chunk
     */
    public void chatStreamWithCallback(String userMessage, Consumer<String> onChunk) {
        try {
            log.debug("Sending Gemini streaming chat request with callback via OneRouter");

            String url = String.format("%s/chat/completions", baseUrl);

            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", userMessage
                            )
                    ),
                    "stream", true
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No error body";
                    log.error("Gemini streaming API error: {} - {}", response.code(), errorBody);
                    throw new IOException("Unexpected response code: " + response.code());
                }

                String responseBody = response.body().string();
                BufferedReader reader = new BufferedReader(new StringReader(responseBody));
                String line;

                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String jsonData = line.substring(6).trim();
                        if (!jsonData.isEmpty() && !jsonData.equals("[DONE]")) {
                            Map<String, Object> chunk = objectMapper.readValue(jsonData, Map.class);
                            String content = extractContentFromOpenAIStream(chunk);
                            if (content != null && !content.isEmpty()) {
                                onChunk.accept(content);
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error calling Gemini streaming API with callback", e);
            throw new RuntimeException("Failed to get streaming response from Gemini: " + e.getMessage(), e);
        }
    }

    /**
     * Extract text content from OpenAI-compatible API response (non-streaming)
     * Format: { "choices": [{ "message": { "content": "..." } }] }
     *
     * @param responseMap Response map from API
     * @return Extracted text content
     */
    @SuppressWarnings("unchecked")
    private String extractContentFromOpenAI(Map<String, Object> responseMap) {
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                if (message != null) {
                    Object content = message.get("content");
                    return content != null ? content.toString() : "";
                }
            }
            return "";
        } catch (Exception e) {
            log.warn("Failed to extract content from OpenAI response: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Extract text content from OpenAI-compatible API streaming response
     * Format: { "choices": [{ "delta": { "content": "..." } }] }
     *
     * @param responseMap Response map from API
     * @return Extracted text content
     */
    @SuppressWarnings("unchecked")
    private String extractContentFromOpenAIStream(Map<String, Object> responseMap) {
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                if (delta != null) {
                    Object content = delta.get("content");
                    return content != null ? content.toString() : "";
                }
            }
            return "";
        } catch (Exception e) {
            log.warn("Failed to extract content from OpenAI streaming response: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Extract text content from native Gemini API response (kept for reference)
     * Format: { "candidates": [{ "content": { "parts": [{ "text": "..." }] } }] }
     *
     * @param responseMap Response map from API
     * @return Extracted text content
     */
    @SuppressWarnings("unchecked")
    @Deprecated
    private String extractContent(Map<String, Object> responseMap) {
        try {
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) responseMap.get("candidates");
            if (candidates != null && !candidates.isEmpty()) {
                Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
                if (content != null) {
                    List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                    if (parts != null && !parts.isEmpty()) {
                        return (String) parts.get(0).get("text");
                    }
                }
            }
            return "";
        } catch (Exception e) {
            log.warn("Failed to extract content from native Gemini response: {}", e.getMessage());
            return "";
        }
    }
}
