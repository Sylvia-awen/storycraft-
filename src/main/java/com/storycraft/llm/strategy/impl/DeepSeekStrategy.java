package com.storycraft.llm.strategy.impl;

import com.storycraft.llm.strategy.LLMStrategy;
import com.storycraft.service.DeepSeekService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * DeepSeek LLM Strategy Implementation
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeepSeekStrategy implements LLMStrategy {

    private final DeepSeekService deepSeekService;

    @Override
    public String chat(String prompt) {
        log.debug("DeepSeek strategy - sending prompt");
        return deepSeekService.chat(prompt);
    }

    @Override
    public String chatStream(String prompt) {
        log.debug("DeepSeek strategy - sending streaming prompt");
        return deepSeekService.chatStream(prompt);
    }

    @Override
    public void chatStreamWithCallback(String prompt, Consumer<String> onChunk) {
        log.debug("DeepSeek strategy - sending streaming prompt with callback");
        deepSeekService.chatStreamWithCallback(prompt, onChunk);
    }

    @Override
    public String getProviderName() {
        return "deepseek";
    }
}
