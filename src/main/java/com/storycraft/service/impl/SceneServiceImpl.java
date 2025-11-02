package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.BgmResourceDO;
import com.storycraft.domain.DubbingResourceDO;
import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.dto.SceneResourcesDTO;
import com.storycraft.mapper.BgmResourceMapper;
import com.storycraft.mapper.DubbingResourceMapper;
import com.storycraft.mapper.EpisodeMapper;
import com.storycraft.mapper.SceneMapper;
import com.storycraft.mapper.StoryboardMapper;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.service.SceneService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 场景服务实现
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class SceneServiceImpl implements SceneService {

    private final SubtitleContentMapper subtitleContentMapper;
    private final StoryboardMapper storyboardMapper;
    private final DubbingResourceMapper dubbingResourceMapper;
    private final BgmResourceMapper bgmResourceMapper;
    private final SceneMapper sceneMapper;
    private final EpisodeMapper episodeMapper;

    @Override
    public SceneResourcesDTO getSceneResources(Long sceneId) {
        if (sceneId == null) {
            throw new IllegalArgumentException("场景ID不能为空");
        }

        log.info("查询场景资源 - sceneId: {}", sceneId);

        SceneResourcesDTO result = new SceneResourcesDTO();
        result.setSceneId(sceneId);

        // 1. 查询台词列表（字幕内容）
        LambdaQueryWrapper<SubtitleContentDO> subtitleWrapper = new LambdaQueryWrapper<>();
        subtitleWrapper.eq(SubtitleContentDO::getSceneId, sceneId)
                .orderByAsc(SubtitleContentDO::getOrderNum)
                .orderByAsc(SubtitleContentDO::getStartTime);
        List<SubtitleContentDO> subtitles = subtitleContentMapper.selectList(subtitleWrapper);
        result.setSubtitles(subtitles);
        log.info("查询到台词数量: {}", subtitles.size());

        // 2. 查询分镜列表（过滤掉 generateType=3 的特殊分镜）
        LambdaQueryWrapper<StoryboardDO> storyboardWrapper = new LambdaQueryWrapper<>();
        storyboardWrapper.eq(StoryboardDO::getSceneId, sceneId)
                .ne(StoryboardDO::getGenerateType, 3)  // 排除特殊分镜（generateType=3）
                .orderByAsc(StoryboardDO::getStoryboardOrder);
        List<StoryboardDO> storyboards = storyboardMapper.selectList(storyboardWrapper);
        result.setStoryboards(storyboards);
        log.info("查询到分镜数量（不含特殊分镜）: {}", storyboards.size());

        // 3. 查询配音资源列表（根据台词内容中的dubbingResourceId查询）
        List<DubbingResourceDO> dubbings;
        // 从台词内容中提取所有非空的dubbingResourceId
        List<Long> dubbingResourceIds = subtitles.stream()
                .map(SubtitleContentDO::getDubbingResourceId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

        if (dubbingResourceIds.isEmpty()) {
            log.info("未找到任何配音资源ID - sceneId: {}", sceneId);
            dubbings = Collections.emptyList();
        } else {
            LambdaQueryWrapper<DubbingResourceDO> dubbingWrapper = new LambdaQueryWrapper<>();
            dubbingWrapper.in(DubbingResourceDO::getId, dubbingResourceIds)
                    .orderByAsc(DubbingResourceDO::getStartTime);
            dubbings = dubbingResourceMapper.selectList(dubbingWrapper);
            log.info("根据台词内容的dubbingResourceId查询到配音资源数量: {} (共{}个ID)", dubbings.size(), dubbingResourceIds.size());
        }
        result.setDubbings(dubbings);

        // 4. 查询BGM资源列表 - 按 seriesId 查询
        SceneDO scene = sceneMapper.selectById(sceneId);
        if (scene == null) {
            throw new IllegalArgumentException("场景不存在，sceneId=" + sceneId);
        }

        List<BgmResourceDO> bgms;
        if (scene.getEpisodeId() == null) {
            log.warn("场景缺少剧集ID，无法查询BGM资源 - sceneId: {}", sceneId);
            bgms = Collections.emptyList();
        } else {
            // 通过 episodeId 查询 Episode，获取 seriesId
            EpisodeDO episode = episodeMapper.selectById(scene.getEpisodeId());
            if (episode == null) {
                log.warn("剧集不存在 - episodeId: {}", scene.getEpisodeId());
                bgms = Collections.emptyList();
            } else if (episode.getSeriesId() == null) {
                log.warn("剧集缺少系列ID - episodeId: {}", episode.getId());
                bgms = Collections.emptyList();
            } else {
                // 按 seriesId 查询 BGM/音效资源
                LambdaQueryWrapper<BgmResourceDO> bgmWrapper = new LambdaQueryWrapper<>();
                bgmWrapper.eq(BgmResourceDO::getSeriesId, episode.getSeriesId())
                        .orderByAsc(BgmResourceDO::getStartTime);
                bgms = bgmResourceMapper.selectList(bgmWrapper);

                log.info("按系列ID查询BGM - seriesId: {}, episodeId: {}, sceneId: {}",
                        episode.getSeriesId(), episode.getId(), sceneId);

                // 打印BGM详情
                if (!bgms.isEmpty()) {
                    log.info("=== BGM详细信息 ===");
                    for (BgmResourceDO bgm : bgms) {
                        log.info("BGM - id: {}, fileId: {}, audioName: {}, startTime: {}, endTime: {}, duration: {}ms, volume: {}, status: {}, seriesId: {}",
                                bgm.getId(), bgm.getFileId(), bgm.getAudioName(),
                                bgm.getStartTime(), bgm.getEndTime(),
                                (bgm.getEndTime() != null && bgm.getStartTime() != null)
                                    ? (bgm.getEndTime() - bgm.getStartTime()) : bgm.getDuration(),
                                bgm.getVolume(), bgm.getStatus(), bgm.getSeriesId());
                    }
                    log.info("统计: BGM {} 个", bgms.size());
                    log.info("==================");
                } else {
                    log.warn("该系列没有任何BGM资源 - seriesId: {}", episode.getSeriesId());
                }
            }
        }
        result.setBgms(bgms);
        log.info("查询到BGM资源总数: {}", bgms.size());

        return result;
    }
}
