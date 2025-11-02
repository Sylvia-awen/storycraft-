package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.domain.*;
import com.storycraft.infrastructure.repository.EpisodeRepository;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.infrastructure.repository.SeriesRepository;
import com.storycraft.mapper.DubbingResourceMapper;
import com.storycraft.mapper.SceneMapper;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.service.EpisodeService;
import com.storycraft.web.dto.ai.GenerateActorLinesReq;
import com.storycraft.web.dto.ai.GenerateBGMReq;
import com.storycraft.web.dto.ai.GenerateImageReq;
import com.storycraft.web.dto.ai.GenerateVideoReq;
import com.storycraft.web.dto.common.PageResp;
import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.episode.EpisodeSummaryResp;
import com.storycraft.web.dto.scene.*;
import com.storycraft.web.dto.subtitle.CreateSubtitleReq;
import com.storycraft.web.dto.subtitle.SubtitleResp;
import com.storycraft.web.dto.subtitle.UpdateSubtitleReq;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 剧集服务实现（MVC架构）
 *
 * @author szzj
 * @date 2025/01/02
 */
@Service
@AllArgsConstructor
public class EpisodeServiceImpl implements EpisodeService {

    private final SeriesRepository seriesRepository;
    private final EpisodeRepository episodeRepository;
    private final SceneRepository sceneRepository;
    private final SceneMapper sceneMapper;
    private final FileUrlGenerator fileUrlGenerator;
    private final SubtitleContentMapper subtitleContentMapper;
    private final DubbingResourceMapper dubbingResourceMapper;

    @Override
    public SceneDO getEpisodeScene(Long id) {
        return sceneRepository.getById(id);
    }

    @Override
    public SceneDO updateEpisodeScene(Long sceneId, UpdateSceneReq req) {
        if (sceneId == null) {
            throw new RuntimeException("场景ID不能为空");
        }

        // 构建场景 DO 对象
        SceneDO sceneDO = new SceneDO();
        sceneDO.setId(sceneId);
        sceneDO.setSceneTitle(req.getSceneName());

        // TODO: 需要实现场景内容和分镜的保存逻辑

        sceneRepository.save(sceneDO);
        return sceneDO;
    }

    @Override
    public List<EpisodeSummaryResp> getEpisodeSummary(String userId) {
        // 查询用户的所有系列
        List<SeriesDO> seriesList = seriesRepository.listByUserId(userId);
        List<EpisodeSummaryResp> summaries = new ArrayList<>();

        for (SeriesDO series : seriesList) {
            // 查询每个系列的剧集
            List<EpisodeDO> episodes = episodeRepository.listBySeriesId(series.getId());

            for (EpisodeDO episode : episodes) {
                EpisodeSummaryResp summary = new EpisodeSummaryResp();
                summary.setEpisodeId(episode.getId());
                summary.setEpisodeName(episode.getEpisodeTitle());
                summary.setSeriesId(series.getId());
                summary.setSeriesName(series.getSeriesName());
                summaries.add(summary);
            }
        }

        return summaries;
    }

    @Override
    public List<String> generateImage(GenerateImageReq req) {
        // TODO: 调用AI生成图片
        return List.of();
    }

    @Override
    public List<String> generateVideo(GenerateVideoReq req) {
        // TODO: 调用AI生成视频
        return List.of();
    }

    @Override
    public List<String> generateBackgroundVoice(GenerateBGMReq req) {
        // TODO: 调用AI生成背景音乐
        return List.of();
    }

    @Override
    public List<String> generateActorLines(GenerateActorLinesReq req) {
        // TODO: 生成演员台词
        return List.of();
    }

    @Override
    public SubtitleResp createSubtitle(CreateSubtitleReq req) {
        // TODO: 实现字幕创建逻辑
        SubtitleResp response = new SubtitleResp();
        response.setStoryboardId(req.getStoryboardId());
        response.setStartTime(req.getStartTime());
        response.setEndTime(req.getEndTime());
        response.setContent(req.getContent());
        return response;
    }

    @Override
    public SubtitleResp updateSubtitle(UpdateSubtitleReq req) {
        // TODO: 实现字幕更新逻辑
        SubtitleResp response = new SubtitleResp();
        response.setFileId(req.getFileId());
        response.setSubtitleContentId(req.getSubtitleContentId());
        response.setAttachmentName(req.getAttachmentName());
        response.setAttachmentPath(req.getAttachmentPath());
        response.setStartTime(req.getStartTime());
        response.setEndTime(req.getEndTime());
        response.setContent(req.getContent());
        return response;
    }

    @Override
    public List<SceneSummaryResp> getEpisodeEpisodes() {
        // 查询所有场景
        List<SceneDO> sceneDOs = sceneMapper.selectList(null);
        List<SceneSummaryResp> result = new ArrayList<>();

        for (SceneDO sceneDO : sceneDOs) {
            SceneSummaryResp info = new SceneSummaryResp();
            info.setSceneId(sceneDO.getId());
            info.setSceneName(sceneDO.getSceneTitle());
            info.setEpisodeId(sceneDO.getEpisodeId());
            result.add(info);
        }

        return result;
    }

    @Override
    public List<SceneContentResp> getSceneContents(Long sceneId, List<String> type) {
        LambdaQueryWrapper<SubtitleContentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SubtitleContentDO::getSceneId, sceneId)
                .in(!CollectionUtils.isEmpty(type), SubtitleContentDO::getScriptType, type)
                .orderByAsc(SubtitleContentDO::getOrderNum)
                .orderByAsc(SubtitleContentDO::getStartTime);
        List<SubtitleContentDO> contents = subtitleContentMapper.selectList(wrapper);
        List<SceneContentResp> result = new ArrayList<>();
        for (SubtitleContentDO content : contents) {
            SceneContentResp resp = toSceneContentResp(content);
            if (resp != null) {
                result.add(resp);
            }
        }
        return result;
    }

    @Override
    public PageResp<SceneContentResp> getSceneContentsPage(Long sceneId, List<String> type, Integer pageNum, Integer pageSize) {
        // 设置默认值
        int currentPage = (pageNum != null && pageNum > 0) ? pageNum : 1;
        int size = (pageSize != null && pageSize > 0) ? pageSize : 10;

        // 创建分页对象
        Page<SubtitleContentDO> page = new Page<>(currentPage, size);

        // 构建查询条件
        LambdaQueryWrapper<SubtitleContentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SubtitleContentDO::getSceneId, sceneId)
                .in(!CollectionUtils.isEmpty(type), SubtitleContentDO::getScriptType, type)
                .orderByAsc(SubtitleContentDO::getOrderNum)
                .orderByAsc(SubtitleContentDO::getStartTime);

        // 执行分页查询
        Page<SubtitleContentDO> resultPage = subtitleContentMapper.selectPage(page, wrapper);

        // 转换为响应对象
        List<SceneContentResp> respList = resultPage.getRecords().stream()
                .map(this::toSceneContentResp)
                .filter(resp -> resp != null)
                .collect(Collectors.toList());

        // 构建分页响应
        return PageResp.<SceneContentResp>builder()
                .records(respList)
                .total(resultPage.getTotal())
                .pageNum(resultPage.getCurrent())
                .pageSize(resultPage.getSize())
                .totalPages(resultPage.getPages())
                .hasNext(resultPage.hasNext())
                .hasPrevious(resultPage.hasPrevious())
                .build();
    }

    @Override
    public SceneContentResp addSceneContent(CreateSceneContentReq req) {
        SubtitleContentDO contentDO = new SubtitleContentDO();
        contentDO.setSceneId(req.getSceneId());
        // type 0->scriptType 1(场景语言), type 1->scriptType 2(对话)
        contentDO.setScriptType(req.getType());
        contentDO.setContent(req.getContent());
        contentDO.setOrderNum(req.getOrderNum());
        contentDO.setFileId(req.getFileId());
        contentDO.setStartTime(req.getStartTime());
        contentDO.setEndTime(req.getEndTime());

        // 如果是背景音乐类型（scriptType=3）且有fileId，查询对应的配音资源ID
        if (req.getType() != null && req.getType() == 3 && req.getFileId() != null && !req.getFileId().isEmpty()) {
            contentDO.setFileId(req.getFileId());
        }

        LocalDateTime now = LocalDateTime.now();
        contentDO.setCreateTime(now);
        contentDO.setUpdateTime(now);

        subtitleContentMapper.insert(contentDO);
        return toSceneContentResp(contentDO);
    }

    @Override
    public void deleteSceneContent(Long contentId) {
        subtitleContentMapper.deleteById(contentId);
    }

    @Override
    public SceneContentResp updateSceneContent(UpdateSceneContentReq req) {
        SubtitleContentDO existing = subtitleContentMapper.selectById(req.getId());
        if (existing == null) {
            return null;
        }

        // 允许修改：content、orderNum、startTime、endTime
        if (req.getContent() != null) {
            existing.setContent(req.getContent());
        }
        if (req.getOrderNum() != null) {
            existing.setOrderNum(req.getOrderNum());
        }
        if (req.getStartTime() != null) {
            existing.setStartTime(req.getStartTime());
        }
        if (req.getEndTime() != null) {
            existing.setEndTime(req.getEndTime());
        }
        existing.setUpdateTime(LocalDateTime.now());

        subtitleContentMapper.updateById(existing);
        return toSceneContentResp(existing);
    }

    @Override
    public SceneDO updateSceneTitle(UpdateSceneTitleReq req) {
        SceneDO scene = sceneRepository.getById(req.getId());
        if (scene == null) {
            throw new RuntimeException("场景不存在: " + req.getId());
        }

        // 只修改标题
        scene.setSceneTitle(req.getSceneTitle());
        scene.setUpdateTime(LocalDateTime.now());

        sceneRepository.save(scene);
        return scene;
    }

    @Override
    public void reorderSceneContent(ReorderReq req) {
        if (req.getIds() == null || req.getIds().isEmpty()) {
            return;
        }

        // 按照入参顺序更新排序号
        for (int i = 0; i < req.getIds().size(); i++) {
            Long contentId = req.getIds().get(i);
            SubtitleContentDO contentDO = subtitleContentMapper.selectById(contentId);
            if (contentDO != null) {
                contentDO.setOrderNum(i + 1);
                contentDO.setUpdateTime(LocalDateTime.now());
                subtitleContentMapper.updateById(contentDO);
            }
        }
    }

    private SceneContentResp toSceneContentResp(SubtitleContentDO subtitle) {
        if (subtitle == null) {
            return null;
        }

        // 查询关联的配音信息
        Long audioId = null;
        String audioUrl = null;
        String roleName = null;

        // 添加日志用于诊断
        org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(this.getClass());
        log.info("=== toSceneContentResp 调用 === subtitleId: {}, dubbingResourceId: {}",
                subtitle.getId(), subtitle.getDubbingResourceId());

        if (subtitle.getDubbingResourceId() != null) {
            // 查询配音资源
            DubbingResourceDO dubbingResource = dubbingResourceMapper.selectById(subtitle.getDubbingResourceId());
            log.info("查询到dubbingResource: {}", dubbingResource != null ? "不为null" : "为null");

            if (dubbingResource != null) {
                log.info("dubbingResource详情 - id: {}, fileId: {}, roleName: {}",
                        dubbingResource.getId(), dubbingResource.getFileId(), dubbingResource.getRoleName());

                audioId = dubbingResource.getId();
                roleName = dubbingResource.getRoleName();
                // 生成音频播放链接
                if (dubbingResource.getFileId() != null) {
                    audioUrl = fileUrlGenerator.generateDownloadUrl(dubbingResource.getFileId());
                    log.info("生成的audioUrl: {}", audioUrl);
                } else {
                    log.warn("dubbingResource.getFileId() 为 null!");
                }
            } else {
                log.warn("dubbingResource 查询结果为 null!");
            }
        } else {
            log.warn("subtitle.getDubbingResourceId() 为 null!");
        }

        // 生成文件下载地址
        String fileId = subtitle.getFileId();
        String fileUrl = null;
        if (fileId != null && !fileId.isEmpty()) {
            fileUrl = fileUrlGenerator.generateDownloadUrl(fileId);
        }

        return SceneContentResp.builder()
                .id(subtitle.getId())
                .sceneId(subtitle.getSceneId())
                .type(subtitle.getScriptType()) // scriptType 1->type 0, scriptType 2->type 1
                .content(subtitle.getContent())
                .orderNum(subtitle.getOrderNum())
                .startTime(subtitle.getStartTime())
                .endTime(subtitle.getEndTime())
                .audioId(audioId)
                .audioUrl(audioUrl)
                .roleName(roleName)
                .fileId(fileId)
                .fileUrl(fileUrl)
                .build();
    }
}
