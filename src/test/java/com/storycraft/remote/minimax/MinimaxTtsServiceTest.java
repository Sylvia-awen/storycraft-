package com.storycraft.remote.minimax;

import com.storycraft.remote.minimax.service.MinimaxTtsService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.FileOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MiniMax TTS 服务测试
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@SpringBootTest
public class MinimaxTtsServiceTest {

    @Autowired
    private MinimaxTtsService minimaxTtsService;

    @Test
    public void testGenerateActorLines() {
        log.info("========== 开始测试生成台词语音 ==========");

        // 准备测试数据
        String text = "今天是不是很开心呀，当然了！";
        String voiceId = "male-qn-qingse";
        Double speed = 1.0;
        int pitch = 0;
        Double volume = 1.0;
        String emotion = "happy";

        log.info("测试参数 - text: {}, voiceId: {}, speed: {}, pitch: {}, volume: {}, emotion: {}",
                text, voiceId, speed, pitch, volume, emotion);

        // 生成语音
        log.info("开始生成语音...");
        byte[] audioBytes = minimaxTtsService.generateActorLines(text, voiceId, speed, pitch, volume, emotion);

        assertNotNull(audioBytes, "音频字节数组不应为null");
        assertTrue(audioBytes.length > 0, "音频字节数组应包含数据");
        log.info("语音生成成功 - 音频大小: {} bytes", audioBytes.length);

        // 保存为文件（可选，便于手动验证）
        try {
            String outputPath = "/tmp/test_actor_lines.mp3";
            try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                fos.write(audioBytes);
                log.info("音频已保存到: {}", outputPath);
            }
        } catch (IOException e) {
            log.warn("保存音频文件失败", e);
        }

        log.info("========== 生成台词语音测试完成 ==========");
    }

    @Test
    public void testGenerateActorLinesSimple() {
        log.info("========== 开始测试生成台词语音（简化版） ==========");

        String text = "你好，这是一段测试台词。";

        log.info("测试参数 - text: {}", text);

        byte[] audioBytes = minimaxTtsService.generateActorLines(text);

        assertNotNull(audioBytes, "音频字节数组不应为null");
        assertTrue(audioBytes.length > 0, "音频字节数组应包含数据");
        log.info("语音生成成功 - 音频大小: {} bytes", audioBytes.length);

        log.info("========== 生成台词语音测试（简化版）完成 ==========");
    }

    @Test
    public void testGenerateWithDifferentEmotions() {
        log.info("========== 开始测试不同情感的语音生成 ==========");

        String text = "今天天气真好！";
        String[] emotions = {"happy", "sad", "angry", "neutral"};

        for (String emotion : emotions) {
            log.info("测试情感: {}", emotion);
            byte[] audioBytes = minimaxTtsService.generateActorLines(
                    text,
                    "male-qn-qingse",
                    1.0,
                    0,
                    1.0,
                    emotion
            );

            assertNotNull(audioBytes, "音频字节数组不应为null");
            assertTrue(audioBytes.length > 0, "音频字节数组应包含数据");
            log.info("情感 {} 的语音生成成功 - 音频大小: {} bytes", emotion, audioBytes.length);
        }

        log.info("========== 不同情感的语音生成测试完成 ==========");
    }

    @Test
    public void testGenerateWithDifferentSpeeds() {
        log.info("========== 开始测试不同语速的语音生成 ==========");

        String text = "这是一段测试文本。";
        Double[] speeds = {0.5, 1.0, 1.5, 2.0};

        for (Double speed : speeds) {
            log.info("测试语速: {}", speed);
            byte[] audioBytes = minimaxTtsService.generateActorLines(
                    text,
                    "male-qn-qingse",
                    speed,
                    0,
                    1.0,
                    null
            );

            assertNotNull(audioBytes, "音频字节数组不应为null");
            assertTrue(audioBytes.length > 0, "音频字节数组应包含数据");
            log.info("语速 {} 的语音生成成功 - 音频大小: {} bytes", speed, audioBytes.length);
        }

        log.info("========== 不同语速的语音生成测试完成 ==========");
    }
}
