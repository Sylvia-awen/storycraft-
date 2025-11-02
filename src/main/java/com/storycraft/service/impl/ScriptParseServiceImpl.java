package com.storycraft.service.impl;

import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.infrastructure.repository.EpisodeRepository;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.infrastructure.repository.SeriesRepository;
import com.storycraft.llm.parser.EpisodeParser;
import com.storycraft.llm.parser.SceneParser;
import com.storycraft.llm.parser.SubtitleParser;
import com.storycraft.mapper.StoryboardMapper;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.service.ScriptParseService;
import com.storycraft.util.video.VideoFactory;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 剧本解析服务实现
 * 负责解析AI生成的剧本文本并保存到数据库
 *
 * @author szzj
 * @date 2025/01/03
 */
@Slf4j
@Service
@AllArgsConstructor
public class ScriptParseServiceImpl implements ScriptParseService {

    private final SeriesRepository seriesRepository;
    private final EpisodeRepository episodeRepository;
    private final SceneRepository sceneRepository;
    private final StoryboardMapper storyboardMapper;
    private final SubtitleContentMapper subtitleContentMapper;
    private final VideoFactory videoFactory;

    @Override
    public void parseAndSave(Long seriesId, String scriptContent) {
        if (seriesId == null || scriptContent == null || scriptContent.trim().isEmpty()) {
            log.warn("参数不满足解析条件: seriesId={}, scriptContent长度={}",
                    seriesId, scriptContent != null ? scriptContent.length() : 0);
            throw new IllegalArgumentException("参数不满足解析条件");
        }

        log.info("========== 开始解析剧本 ==========");
        log.info("seriesId: {}", seriesId);

        // 获取系列信息
        var series = seriesRepository.getById(seriesId);
        if (series == null) {
            log.error("系列不存在: seriesId={}", seriesId);
            throw new IllegalArgumentException("系列不存在: seriesId=" + seriesId);
        }
        String userId = series.getUserId();

        // === 步骤1: 解析剧集 (在事务外执行,不涉及数据库) ===
        log.info("步骤1: 解析剧集");
        List<EpisodeDO> episodes = EpisodeParser.parse(scriptContent, seriesId);
        if (episodes.isEmpty()) {
            log.error("❌ 没有解析到剧集,终止流程");
            return;
        }

        // === 步骤2: 解析场景 (在事务外执行,不涉及数据库) ===
        log.info("步骤2: 解析场景");
        List<SceneDO> scenes = SceneParser.parse(scriptContent);
        if (scenes.isEmpty()) {
            log.error("❌ 没有解析到场景,终止流程");
            return;
        }

        // === 步骤3: 解析字幕/台词 (在事务外执行,不涉及数据库) ===
        log.info("步骤3: 解析字幕/台词");
        List<SubtitleContentDO> subtitles = SubtitleParser.parse(scriptContent);
        if (subtitles.isEmpty()) {
            log.error("❌ 没有解析到字幕/台词,终止流程");
            return;
        }

        // === 步骤4: 保存到数据库 (小事务,不包含耗时操作) ===
        log.info("步骤4: 保存到数据库");
        List<Long> sceneIds = saveToDatabaseInTransaction(seriesId, userId, episodes, scenes, subtitles);

        // === 步骤5: 异步生成占位视频 (在事务外执行) ===
        log.info("步骤5: 异步生成占位视频");
        generatePlaceholderVideosAsync(sceneIds);

        log.info("========== 剧本解析完成 ==========");
    }

    /**
     * 在事务中保存所有数据 (不包含耗时的文件操作)
     *
     * @return 保存的场景ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    protected List<Long> saveToDatabaseInTransaction(Long seriesId, String userId,
                                                      List<EpisodeDO> episodes,
                                                      List<SceneDO> scenes,
                                                      List<SubtitleContentDO> subtitles) {
        log.info("    开始保存数据到数据库 (事务内): {} 个剧集, {} 个场景, {} 条字幕",
                episodes.size(), scenes.size(), subtitles.size());

        List<Long> sceneIds = new ArrayList<>();
        int episodeIndex = 0;
        int sceneGlobalIndex = 0;
        int subtitleGlobalIndex = 0;

        for (EpisodeDO episode : episodes) {
            episodeIndex++;
            log.info("    === 处理剧集 {}/{}: {} ===", episodeIndex, episodes.size(), episode.getEpisodeTitle());

            // 保存剧集
            Long episodeId;
            try {
                episodeId = episodeRepository.save(episode);
                episode.setId(episodeId);
                log.info("      ✅ 剧集已保存: episodeId={}, title={}", episodeId, episode.getEpisodeTitle());
            } catch (Exception e) {
                log.error("      ❌ 剧集保存失败: title={}", episode.getEpisodeTitle(), e);
                throw new RuntimeException("剧集保存失败: " + e.getMessage(), e);
            }

            // 找出属于该剧集的场景
            List<SceneDO> episodeScenes = new ArrayList<>();
            while (sceneGlobalIndex < scenes.size()) {
                SceneDO scene = scenes.get(sceneGlobalIndex);

                if (scene.getSceneOrder() == episodeScenes.size() + 1) {
                    episodeScenes.add(scene);
                    sceneGlobalIndex++;
                } else {
                    break;
                }
            }

            log.info("      该剧集包含 {} 个场景", episodeScenes.size());

            // 保存该剧集的所有场景
            for (SceneDO scene : episodeScenes) {
                scene.setEpisodeId(episodeId);
                scene.setUserId(userId);

                Long sceneId;
                try {
                    sceneId = sceneRepository.save(scene);
                    scene.setId(sceneId);
                    sceneIds.add(sceneId); // 收集场景ID用于后续生成视频
                    log.info("        ✅ 场景已保存: sceneId={}, title={}, order={}",
                            sceneId, scene.getSceneTitle(), scene.getSceneOrder());
                } catch (Exception e) {
                    log.error("        ❌ 场景保存失败: title={}, order={}",
                            scene.getSceneTitle(), scene.getSceneOrder(), e);
                    throw new RuntimeException("场景保存失败: " + e.getMessage(), e);
                }

                // 找出属于该场景的字幕
                List<SubtitleContentDO> sceneSubtitles = new ArrayList<>();
                while (subtitleGlobalIndex < subtitles.size()) {
                    SubtitleContentDO subtitle = subtitles.get(subtitleGlobalIndex);
                    sceneSubtitles.add(subtitle);
                    subtitleGlobalIndex++;

                    if (sceneSubtitles.size() >= subtitles.size() / scenes.size()) {
                        break;
                    }
                }

                // 批量保存字幕和分镜
                saveSubtitleContentsBatch(sceneId, sceneSubtitles);
            }
        }

        log.info("    ========== 数据保存完成 (事务内) ==========");
        log.info("    已保存: {} 个剧集, {} 个场景, {} 条字幕", episodeIndex, sceneGlobalIndex, subtitleGlobalIndex);

        return sceneIds;
    }

    /**
     * 异步生成占位视频 (在事务外执行,避免阻塞)
     */
    private void generatePlaceholderVideosAsync(List<Long> sceneIds) {
        log.info("    开始为 {} 个场景生成占位视频 (异步)", sceneIds.size());

        for (Long sceneId : sceneIds) {
            try {
                generatePlaceholderVideoForScene(sceneId);
            } catch (Exception e) {
                log.error("        ❌ 场景占位视频生成失败: sceneId={}, 继续处理下一个", sceneId, e);
                // 继续处理其他场景,不抛出异常
            }
        }

        log.info("    占位视频生成完成");
    }


    /**
     * 为场景生成占位视频
     */
    private void generatePlaceholderVideoForScene(Long sceneId) {
        log.info("          生成场景占位视频: sceneId={}", sceneId);

        SceneDO persistedScene = sceneRepository.getById(sceneId);
        if (persistedScene == null) {
            log.warn("          场景不存在,跳过生成: sceneId={}", sceneId);
            return;
        }

        String existingFileId = persistedScene.getFileId();
        if (existingFileId != null && !existingFileId.isBlank()) {
            log.info("          场景已有文件ID, 跳过生成: sceneId={}, fileId={}", sceneId, existingFileId);
            return;
        }

        String uploadOwner = sceneId.toString();
        try {
            String fileId = videoFactory.createBlankVideoWithUpload(uploadOwner, 60);
            SceneDO update = new SceneDO();
            update.setId(sceneId);
            update.setFileId(fileId);
            update.setUpdateTime(LocalDateTime.now());
            sceneRepository.save(update);

            log.info("          ✅ 场景占位视频生成完成: sceneId={}, fileId={}", sceneId, fileId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("          ❌ 场景占位视频生成被中断: sceneId={}", sceneId, e);
            throw new RuntimeException("占位视频生成被中断", e);
        } catch (IOException e) {
            log.error("          ❌ 场景占位视频生成失败: sceneId={}", sceneId, e);
            throw new RuntimeException("占位视频生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量保存字幕内容列表 (优化性能)
     */
    private void saveSubtitleContentsBatch(Long sceneId, List<SubtitleContentDO> contents) {
        log.info("            批量保存字幕: sceneId={}, 内容数量={}",
                sceneId, contents != null ? contents.size() : 0);

        if (contents == null || contents.isEmpty()) {
            log.warn("            字幕内容列表为空,跳过保存");
            return;
        }

        // 设置字幕公共字段
        LocalDateTime now = LocalDateTime.now();
        int contentIndex = 0;
        for (SubtitleContentDO content : contents) {
            contentIndex++;
            content.setSceneId(sceneId);
            content.setOrderNum(contentIndex); // 设置排序字段
            content.setCreateTime(now);
            content.setUpdateTime(now);
        }

        // 批量插入字幕
        for (SubtitleContentDO content : contents) {
            subtitleContentMapper.insert(content);
        }
        log.info("            ✅ 批量保存 {} 条字幕完成", contents.size());
    }

    /**
     * 为字幕内容生成分镜
     *
     * @param sceneId 场景ID
     * @param subtitleId 字幕ID
     * @param contentIndex 内容序号
     */
    private void generateStoryboardForSubtitle(Long sceneId, Long subtitleId, int contentIndex) {
        log.info("              为字幕生成分镜: subtitleId={}", subtitleId);

        // 创建分镜
        StoryboardDO storyboard = new StoryboardDO();
        storyboard.setSceneId(sceneId);
        storyboard.setStoryboardName("Content-" + contentIndex);
        storyboard.setStoryboardOrder(contentIndex);
        storyboard.setCreateTime(LocalDateTime.now());
        storyboard.setUpdateTime(LocalDateTime.now());

        storyboardMapper.insert(storyboard);
        Long storyboardId = storyboard.getId();
        log.info("              分镜已创建: storyboardId={}", storyboardId);
    }
}
