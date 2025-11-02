package com.storycraft.llm.strategy;

import java.util.function.Consumer;

/**
 * LLM Strategy Interface
 * Defines common interface for different LLM providers
 */
public interface LLMStrategy {

    /**
     * Send a prompt and get response (non-streaming)
     *
     * @param prompt The prompt to send
     * @return Response content
     */
    String chat(String prompt);

    /**
     * Send a prompt and get streaming response
     * Note: Streaming is collected internally and returns complete content
     *
     * @param prompt The prompt to send
     * @return Complete response content
     */
    String chatStream(String prompt);

    /**
     * Send a prompt and get streaming response with callback
     * Callback is invoked for each chunk received in real-time
     *
     * @param prompt The prompt to send
     * @param onChunk Callback function for each chunk
     */
    void chatStreamWithCallback(String prompt, Consumer<String> onChunk);

    /**
     * Get the provider name
     *
     * @return Provider name (e.g., "deepseek", "gpt", "gemini")
     */
    String getProviderName();
}
