package com.storycraft.llm;

import cn.hutool.core.io.FileUtil;
import com.storycraft.llm.dto.EpisodeGenerationRequest;
import com.storycraft.llm.dto.EpisodeGenerationResponse;
import com.storycraft.llm.util.EpisodeGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EpisodeGeneratorTest {

    @Autowired
    private EpisodeGenerator episodeGenerator;


    @Test
    public void testSimpleGenerate() {
        EpisodeGenerationResponse result = episodeGenerator.generate("说一句你好");
        System.out.println("Simple: " + result.getContent());
    }

    @Test
    public void testStreamingGenerate() {
        String prompt = FileUtil.readUtf8String("test.txt");
        System.out.println("=== Streaming with callback (real-time) ===");
        episodeGenerator.generateWithCallback(prompt, chunk -> {
            System.out.print(chunk); // Print each chunk as it arrives
            System.out.flush();
        });
        System.out.println("\n=== Streaming complete ===");
    }

    @Test
    public void testFullGenerate() {
        EpisodeGenerationRequest request = EpisodeGenerationRequest.builder()
                .prompt("说一句你好")
                .provider("deepseek")
                .streaming(false)
                .build();

        EpisodeGenerationResponse response = episodeGenerator.generate(request);
        System.out.println("Success: " + response.getSuccess());
        System.out.println("Content: " + response.getContent());
    }
}
