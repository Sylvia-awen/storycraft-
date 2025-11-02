package com.storycraft.service;

import com.storycraft.web.dto.ai.GenerateActorLinesReq;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 演员台词音频生成测试
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@SpringBootTest
public class AiServiceActorLinesTest {

    @Autowired
    private AiService aiService;

    @Test
    public void testGenerateActorLines() {
        log.info("========== 开始测试生成演员台词音频 ==========");

        // 准备测试数据
        GenerateActorLinesReq req = new GenerateActorLinesReq();
        req.setEpisodeSceneId("test_scene_001");
        req.setUserInput("今天是不是很开心呀，当然了！");
        req.setSpeaker("男孩");
        req.setSpeed(1.0);
        req.setPitch(0);
        req.setVolume(1.0);
        req.setEmotion("happy");

        log.info("测试参数 - episodeSceneId: {}, text: {}, speaker: {}, emotion: {}",
                req.getEpisodeSceneId(), req.getUserInput(), req.getSpeaker(), req.getEmotion());

        // 生成台词音频
        log.info("开始生成台词音频...");
        List<String> fileIds = aiService.generateActorLines(req);

        assertNotNull(fileIds, "返回的文件ID列表不应为null");
        assertFalse(fileIds.isEmpty(), "返回的文件ID列表不应为空");
        log.info("台词音频生成成功 - fileId: {}", fileIds.get(0));

        log.info("========== 生成演员台词音频测试完成 ==========");
    }

    @Test
    public void testGenerateActorLinesWithDifferentSpeakers() {
        log.info("========== 开始测试不同说话人的台词音频生成 ==========");

        String[] speakers = {"男孩", "女孩", "中年人", "老年人"};
        String text = "你好，这是一段测试台词。";

        for (String speaker : speakers) {
            log.info("测试说话人: {}", speaker);

            GenerateActorLinesReq req = new GenerateActorLinesReq();
            req.setEpisodeSceneId("test_scene_speaker_" + speaker);
            req.setUserInput(text);
            req.setSpeaker(speaker);
            req.setSpeed(1.0);
            req.setPitch(0);
            req.setVolume(1.0);
            req.setEmotion("neutral");

            List<String> fileIds = aiService.generateActorLines(req);

            assertNotNull(fileIds, "返回的文件ID列表不应为null");
            assertFalse(fileIds.isEmpty(), "返回的文件ID列表不应为空");
            log.info("说话人 {} 的台词音频生成成功 - fileId: {}", speaker, fileIds.get(0));
        }

        log.info("========== 不同说话人的台词音频生成测试完成 ==========");
    }

    @Test
    public void testGenerateActorLinesWithDifferentEmotions() {
        log.info("========== 开始测试不同情感的台词音频生成 ==========");

        String[] emotions = {"happy", "sad", "angry", "neutral"};
        String text = "今天天气真好！";

        for (String emotion : emotions) {
            log.info("测试情感: {}", emotion);

            GenerateActorLinesReq req = new GenerateActorLinesReq();
            req.setEpisodeSceneId("test_scene_emotion_" + emotion);
            req.setUserInput(text);
            req.setSpeaker("男孩");
            req.setSpeed(1.0);
            req.setPitch(0);
            req.setVolume(1.0);
            req.setEmotion(emotion);

            List<String> fileIds = aiService.generateActorLines(req);

            assertNotNull(fileIds, "返回的文件ID列表不应为null");
            assertFalse(fileIds.isEmpty(), "返回的文件ID列表不应为空");
            log.info("情感 {} 的台词音频生成成功 - fileId: {}", emotion, fileIds.get(0));
        }

        log.info("========== 不同情感的台词音频生成测试完成 ==========");
    }

    @Test
    public void testGenerateActorLinesWithEmptyText() {
        log.info("========== 测试空文本（应抛出异常） ==========");

        GenerateActorLinesReq req = new GenerateActorLinesReq();
        req.setEpisodeSceneId("test_scene_empty");
        req.setUserInput("");
        req.setSpeaker("男孩");

        Exception exception = assertThrows(RuntimeException.class, () -> {
            aiService.generateActorLines(req);
        });

        log.info("成功捕获异常: {}", exception.getMessage());
        assertTrue(exception.getMessage().contains("台词文本不能为空"));

        log.info("========== 空文本测试完成 ==========");
    }
}
