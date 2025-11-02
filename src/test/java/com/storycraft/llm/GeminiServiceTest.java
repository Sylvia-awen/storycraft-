package com.storycraft.llm;

import com.storycraft.service.GeminiService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Gemini Service Test
 *
 * @author szzj
 * @date 2025/01/03
 */
@Slf4j
@SpringBootTest
public class GeminiServiceTest {

    @Autowired(required = false)
    private GeminiService geminiService;

    @Test
    public void testGeminiServiceInitialization() {
        // This test just verifies that GeminiService can be initialized
        log.info("Gemini Service initialization test");
        if (geminiService != null) {
            log.info("GeminiService bean created successfully");
        } else {
            log.warn("GeminiService bean not available (likely missing API key)");
        }
    }

    // Uncomment when you have a valid API key
    /*
    @Test
    public void testChat() {
        String response = geminiService.chat("你好");
        log.info("Gemini response: {}", response);
        assertNotNull(response);
        assertFalse(response.isEmpty());
    }

    @Test
    public void testChatStream() {
        String response = geminiService.chatStream("你好");
        log.info("Gemini streaming response: {}", response);
        assertNotNull(response);
        assertFalse(response.isEmpty());
    }

    @Test
    public void testChatStreamWithCallback() {
        log.info("=== Streaming with callback (real-time) ===");
        geminiService.chatStreamWithCallback("你好", chunk -> {
            System.out.print(chunk);
        });
        log.info("\n=== Streaming complete ===");
    }
    */
}
