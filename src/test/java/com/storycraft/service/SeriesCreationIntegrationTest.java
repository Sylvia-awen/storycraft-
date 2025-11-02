package com.storycraft.service;

import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.SeriesDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.infrastructure.repository.EpisodeRepository;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.infrastructure.repository.SeriesRepository;
import com.storycraft.mapper.StoryboardMapper;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncReq;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncResp;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 系列创建集成测试
 * 测试完整的系列创建流程：创建系列 → AI生成剧本 → 解析保存 → 验证数据
 *
 * @author szzj
 * @date 2025/10/06
 */
@Slf4j
@SpringBootTest
public class SeriesCreationIntegrationTest {

    @Autowired
    private SeriesService seriesService;

    @Autowired
    private SeriesRepository seriesRepository;

    @Autowired
    private EpisodeRepository episodeRepository;

    @Autowired
    private SceneRepository sceneRepository;

    @Autowired
    private StoryboardMapper storyboardMapper;

    @Autowired
    private SubtitleContentMapper subtitleContentMapper;

    @Autowired
    private ScriptParseService scriptParseService;

    /**
     * 测试完整的系列创建流程
     * 注意：此测试会调用真实的 LLM API，需要配置正确的 API 密钥和 Prompt Manager Token
     */
    @Test
    public void testCreateSeriesWithRealLLM() {
        log.info("========== 开始系列创建集成测试 ==========");

        // 1. 准备创建请求
        CreateEpisodeAsyncReq request = new CreateEpisodeAsyncReq();
        request.setUserId("test_user_integration");
        request.setSeriesName("测试系列-集成测试");
        request.setSeriesDescription("这是一个集成测试创建的系列");
        request.setUserInput("创建一个关于太空探险的短剧，包含2集，每集2个场景");
        request.setProvider("deepseek");

        log.info("步骤1: 调用 createSeriesAsync");

        // 注意：需要替换为实际的 Prompt Manager Token
        String promptManagerToken = "YOUR_PROMPT_MANAGER_TOKEN";

        // 2. 创建系列（异步）
        CreateEpisodeAsyncResp response = seriesService.createSeriesAsync(request, promptManagerToken);

        assertNotNull(response);
        assertNotNull(response.getSeriesId());
        log.info("系列创建响应: seriesId={}, message={}", response.getSeriesId(), response.getMessage());

        Long seriesId = response.getSeriesId();

        // 3. 等待异步任务完成（实际场景应该轮询进度接口）
        log.info("步骤2: 等待异步生成任务完成（等待30秒）");
        try {
            Thread.sleep(30000); // 等待30秒，根据实际情况调整
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 4. 验证系列状态
        log.info("步骤3: 验证系列数据");
        SeriesDO series = seriesRepository.getById(seriesId);
        assertNotNull(series, "系列应该存在");
        log.info("系列状态: generationStatus={}", series.getGenerationStatus());

        // 如果生成失败，输出错误信息
        if ("FAILED".equals(series.getGenerationStatus())) {
            log.error("系列生成失败: {}", series.getErrorMessage());
            fail("系列生成失败: " + series.getErrorMessage());
        }

        assertEquals("COMPLETED", series.getGenerationStatus(), "系列应该生成完成");
        assertNotNull(series.getContent(), "应该保存了生成的内容");
        log.info("生成内容长度: {} 字符", series.getContent().length());

        // 5. 验证剧集数据
        log.info("步骤4: 验证剧集数据");
        List<EpisodeDO> episodes = episodeRepository.listBySeriesId(seriesId);
        assertNotNull(episodes, "剧集列表不应为空");
        assertTrue(episodes.size() > 0, "应该至少有一个剧集");
        log.info("剧集数量: {}", episodes.size());

        for (EpisodeDO episode : episodes) {
            log.info("  剧集{}: id={}, title={}",
                    episode.getEpisodeNumber(), episode.getId(), episode.getEpisodeTitle());

            // 6. 验证场景数据
            List<SceneDO> scenes = sceneRepository.listByEpisodeId(episode.getId());
            assertNotNull(scenes, "场景列表不应为空");
            log.info("    场景数量: {}", scenes.size());

            for (SceneDO scene : scenes) {
                log.info("      场景{}: id={}, title={}",
                        scene.getSceneOrder(), scene.getId(), scene.getSceneTitle());

                // 7. 验证字幕数据 (替代原来的场景内容)
                List<SubtitleContentDO> sceneSubtitles = subtitleContentMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SubtitleContentDO>()
                                .eq(SubtitleContentDO::getSceneId, scene.getId()));
                assertNotNull(sceneSubtitles, "字幕列表不应为空");
                log.info("        字幕数量: {}", sceneSubtitles.size());

                for (SubtitleContentDO subtitle : sceneSubtitles) {
                    log.info("          字幕: scriptType={}, 时间={}~{}, 内容长度={}",
                            subtitle.getScriptType(),
                            subtitle.getStartTime(),
                            subtitle.getEndTime(),
                            subtitle.getContent() != null ? subtitle.getContent().length() : 0);
                }

                // 8. 验证分镜数据
                List<StoryboardDO> storyboards = storyboardMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StoryboardDO>()
                                .eq(StoryboardDO::getSceneId, scene.getId())
                                .orderByAsc(StoryboardDO::getStoryboardOrder));
                assertNotNull(storyboards, "分镜列表不应为空");
                log.info("        分镜数量: {}", storyboards.size());

                for (StoryboardDO storyboard : storyboards) {
                    log.info("          分镜{}: id={}, name={}",
                            storyboard.getStoryboardOrder(),
                            storyboard.getId(),
                            storyboard.getStoryboardName());

                    // 9. 验证字幕数据
                    List<SubtitleContentDO> subtitles = subtitleContentMapper.selectList(
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SubtitleContentDO>()
                                    .eq(SubtitleContentDO::getSceneId, scene.getId()));
                    assertNotNull(subtitles, "字幕列表不应为空");
                    log.info("            字幕数量: {}", subtitles.size());

                    for (SubtitleContentDO subtitle : subtitles) {
                        log.info("              字幕: 时间={}~{}, 内容长度={}",
                                subtitle.getStartTime(),
                                subtitle.getEndTime(),
                                subtitle.getContent() != null ? subtitle.getContent().length() : 0);

                        // 验证字幕内容不为空
                        assertNotNull(subtitle.getContent(), "字幕内容不应为空");
                        assertNotNull(subtitle.getStartTime(), "字幕开始时间不应为空");
                        assertNotNull(subtitle.getEndTime(), "字幕结束时间不应为空");
                    }
                }
            }
        }

        log.info("========== 系列创建集成测试完成 ==========");
        log.info("测试总结:");
        log.info("  - 系列ID: {}", seriesId);
        log.info("  - 剧集数量: {}", episodes.size());
        log.info("  - 生成状态: {}", series.getGenerationStatus());
    }
}
