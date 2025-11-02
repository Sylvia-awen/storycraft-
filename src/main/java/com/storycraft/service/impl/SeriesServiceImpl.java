package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.common.GenerationStatus;
import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.SeriesDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.dto.EpisodeWithScenesDTO;
import com.storycraft.dto.SceneWithSubtitlesDTO;
import com.storycraft.dto.SeriesDetailDTO;
import com.storycraft.infrastructure.repository.EpisodeRepository;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.infrastructure.repository.SeriesRepository;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.service.SeriesService;
import com.storycraft.service.task.SeriesGenerationTask;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncReq;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncResp;
import com.storycraft.web.dto.series.SceneSimpleDTO;
import com.storycraft.web.dto.series.SeriesDetailSimpleResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 系列服务实现（MVC架构）
 *
 * @author szzj
 * @date 2025/01/02
 */
@Slf4j
@Service
@AllArgsConstructor
public class SeriesServiceImpl implements SeriesService {

    private final SeriesRepository seriesRepository;
    private final EpisodeRepository episodeRepository;
    private final SceneRepository sceneRepository;
    private final SeriesGenerationTask seriesGenerationTask;
    private final SubtitleContentMapper subtitleContentMapper;
    private final FileUrlGenerator fileUrlGenerator;

    @Override
    public CreateEpisodeAsyncResp createSeriesAsync(CreateEpisodeAsyncReq req, String promptManagerToken) {
        log.info("开始异步创建系列，用户ID: {}", req.getUserId());

        // 1. 创建系列 DO（状态为PENDING）
        SeriesDO series = new SeriesDO();
        series.setUserId(req.getUserId());
        series.setSeriesName(req.getSeriesName() != null ? req.getSeriesName() : "默认系列");
        series.setSeriesDescription(req.getSeriesDescription());
        series.setUserInput(req.getUserInput());
        series.setPrompt(req.getUserInput()); // 保存用户输入作为prompt
        series.setGenerationStatus(GenerationStatus.PENDING.getCode());
        series.setCreateTime(LocalDateTime.now());
        series.setUpdateTime(LocalDateTime.now());
        Long seriesId = seriesRepository.save(series);

        log.info("系列创建成功 - seriesId: {}", seriesId);

        // 2. 异步执行剧本生成任务
        seriesGenerationTask.generateSeriesAsync(seriesId, req, promptManagerToken);

        // 3. 返回系列ID
        CreateEpisodeAsyncResp response = new CreateEpisodeAsyncResp();
        response.setSeriesId(seriesId);
        response.setMessage("剧本生成任务已启动");

        return response;
    }

    @Override
    public Long createSeries(SeriesDO seriesDO) {
        return seriesRepository.save(seriesDO);
    }

    @Override
    public SeriesDetailDTO getSeriesDetail(Long seriesId, boolean includeEpisodes) {
        // 1. 查询系列
        SeriesDO series = seriesRepository.getById(seriesId);
        if (series == null) {
            return null;
        }

        // 2. 组装返回 DTO
        SeriesDetailDTO result = new SeriesDetailDTO();
        result.setSeries(series);
        if (!includeEpisodes) {
            result.setEpisodes(Collections.emptyList());
            return result;
        }

        // 3. 查询剧集及场景
        List<EpisodeDO> episodes = episodeRepository.listBySeriesId(seriesId);
        Map<Long, List<SceneDO>> episodeScenesMap = new HashMap<>();
        List<Long> sceneIds = new ArrayList<>();
        for (EpisodeDO episode : episodes) {
            List<SceneDO> scenes = sceneRepository.listByEpisodeId(episode.getId());
            episodeScenesMap.put(episode.getId(), scenes);
            for (SceneDO scene : scenes) {
                if (scene.getId() != null) {
                    sceneIds.add(scene.getId());
                }
            }
        }

        // 4. 查询字幕并按场景聚合
        Map<Long, List<SubtitleContentDO>> subtitleByScene = new HashMap<>();
        if (!sceneIds.isEmpty()) {
            List<SubtitleContentDO> subtitles = subtitleContentMapper.selectList(
                    new LambdaQueryWrapper<SubtitleContentDO>()
                            .in(SubtitleContentDO::getSceneId, sceneIds));
            for (SubtitleContentDO subtitle : subtitles) {
                Long sceneId = subtitle.getSceneId();
                if (sceneId == null) {
                    continue;
                }
                subtitleByScene.computeIfAbsent(sceneId, key -> new ArrayList<>()).add(subtitle);
            }
        }

        // 5. 组装剧集与场景+字幕
        List<EpisodeWithScenesDTO> episodeDTOs = new ArrayList<>();
        for (EpisodeDO episode : episodes) {
            List<SceneDO> scenes = episodeScenesMap.getOrDefault(episode.getId(), Collections.emptyList());
            List<SceneWithSubtitlesDTO> sceneDTOs = new ArrayList<>();
            for (SceneDO scene : scenes) {
                SceneWithSubtitlesDTO sceneDTO = new SceneWithSubtitlesDTO();
                sceneDTO.setScene(scene);
                List<SubtitleContentDO> sceneSubtitles = subtitleByScene.get(scene.getId());
                sceneDTO.setSubtitles(sceneSubtitles != null ? sceneSubtitles : Collections.emptyList());
                sceneDTOs.add(sceneDTO);
            }

            EpisodeWithScenesDTO episodeDTO = new EpisodeWithScenesDTO();
            episodeDTO.setEpisode(episode);
            episodeDTO.setScenes(sceneDTOs);
            episodeDTOs.add(episodeDTO);
        }

        result.setEpisodes(episodeDTOs);
        return result;
    }

    @Override
    public SeriesDO getLatestSeriesByUserId(String userId) {
        List<SeriesDO> seriesList = seriesRepository.listByUserId(userId);
        if (seriesList == null || seriesList.isEmpty()) {
            return null;
        }
        return seriesList.get(0);
    }

    @Override
    public void deleteSeries(Long seriesId) {
        seriesRepository.deleteById(seriesId);
    }

    @Override
    public SeriesDetailSimpleResp getSeriesDetailSimple(Long seriesId, String userId) {
        // 参数校验
        if (seriesId == null && (userId == null || userId.trim().isEmpty())) {
            throw new IllegalArgumentException("seriesId和userId不能同时为空");
        }

        // 1. 查询系列信息
        SeriesDO series;
        if (seriesId != null) {
            // 如果提供了seriesId，直接查询
            series = seriesRepository.getById(seriesId);
        } else {
            // 如果没有提供seriesId，根据userId查询最新系列
            log.info("根据userId查询最新系列 - userId: {}", userId);
            series = getLatestSeriesByUserId(userId);
        }

        if (series == null) {
            log.warn("系列不存在 - seriesId: {}, userId: {}", seriesId, userId);
            return null;
        }
        seriesId = series.getId();
        // 使用查询到的系列ID
        Long actualSeriesId = series.getId();
        String userInput = series.getUserInput();
        log.info("查询系列详情 - seriesId: {}", actualSeriesId);

        // 2. 查询该系列下所有剧集
        List<EpisodeDO> episodes = episodeRepository.listBySeriesId(actualSeriesId);

        // 3. 查询所有剧集的场景,并收集场景ID
        List<SceneSimpleDTO> allScenes = new ArrayList<>();
        List<Long> sceneIds = new ArrayList<>();

        for (EpisodeDO episode : episodes) {
            List<SceneDO> scenes = sceneRepository.listByEpisodeId(episode.getId());
            for (SceneDO scene : scenes) {
                if (scene.getId() != null) {
                    sceneIds.add(scene.getId());
                }

                SceneSimpleDTO sceneDTO = new SceneSimpleDTO();
                sceneDTO.setSceneId(scene.getId());
                sceneDTO.setSceneName(scene.getSceneTitle());

                // 生成视频预览地址
                if (scene.getFileId() != null && !scene.getFileId().trim().isEmpty()) {
                    sceneDTO.setVideoPreviewFileId(scene.getFileId());  // 新增:返回文件ID
                    String videoUrl = fileUrlGenerator.generateDownloadUrl(scene.getFileId());
                    sceneDTO.setVideoPreviewUrl(videoUrl);
                }

                // 设置生成参数
                sceneDTO.setImageSize(scene.getImageSize());
                sceneDTO.setAspectRatio(scene.getAspectRatio());

                allScenes.add(sceneDTO);
            }
        }

        // 4. 查询所有场景的字幕并按场景ID聚合
        Map<Long, List<SubtitleContentDO>> subtitlesByScene = new HashMap<>();
        if (!sceneIds.isEmpty()) {
            log.info("查询字幕 - 场景数量: {}", sceneIds.size());
            List<SubtitleContentDO> subtitles = subtitleContentMapper.selectList(
                    new LambdaQueryWrapper<SubtitleContentDO>()
                            .in(SubtitleContentDO::getSceneId, sceneIds));
            log.info("查询到字幕数量: {}", subtitles.size());

            for (SubtitleContentDO subtitle : subtitles) {
                Long sceneId = subtitle.getSceneId();
                if (sceneId != null) {
                    subtitlesByScene.computeIfAbsent(sceneId, key -> new ArrayList<>()).add(subtitle);
                }
            }
        }

        // 5. 为每个场景设置字幕列表
        for (SceneSimpleDTO sceneDTO : allScenes) {
            List<SubtitleContentDO> sceneSubtitles = subtitlesByScene.get(sceneDTO.getSceneId());
            sceneDTO.setSubtitles(sceneSubtitles != null ? sceneSubtitles : Collections.emptyList());
        }

        // 6. 组装响应
        SeriesDetailSimpleResp resp = new SeriesDetailSimpleResp();
        resp.setSeriesContent(series.getContent()); // 系列内容使用AI生成的剧本内容
        resp.setScenes(allScenes);

        // 7. 设置进度信息
        resp.setGenerationStatus(series.getGenerationStatus());
        resp.setGenerationStatusDesc(getGenerationStatusDescription(series.getGenerationStatus()));
        resp.setErrorMessage(series.getErrorMessage());
        resp.setUserInput(userInput);
        resp.setSeriesId(seriesId);
        return resp;
    }

    /**
     * 获取生成状态描述
     */
    private String getGenerationStatusDescription(String status) {
        if (status == null) {
            return "未知";
        }
        try {
            GenerationStatus generationStatus = GenerationStatus.valueOf(status);
            return generationStatus.getDescription();
        } catch (IllegalArgumentException e) {
            return "未知";
        }
    }

}
