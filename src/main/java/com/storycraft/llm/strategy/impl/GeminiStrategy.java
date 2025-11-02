package com.storycraft.llm.strategy.impl;

import com.storycraft.llm.strategy.LLMStrategy;
import com.storycraft.service.GeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * Gemini LLM Strategy Implementation
 *
 * @author szzj
 * @date 2025/01/03
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeminiStrategy implements LLMStrategy {

    private final GeminiService geminiService;

    @Override
    public String chat(String prompt) {
        log.debug("Gemini strategy - sending prompt");
        return geminiService.chat(prompt);
    }

    @Override
    public String chatStream(String prompt) {
        log.debug("Gemini strategy - sending streaming prompt");
        return geminiService.chatStream(prompt);
    }

    @Override
    public void chatStreamWithCallback(String prompt, Consumer<String> onChunk) {
        log.debug("Gemini strategy - sending streaming prompt with callback");
        geminiService.chatStreamWithCallback(prompt, onChunk);
    }

    @Override
    public String getProviderName() {
        return "gemini";
    }
}
