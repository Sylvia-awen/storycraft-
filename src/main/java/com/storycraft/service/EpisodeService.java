package com.storycraft.service;


import com.storycraft.domain.SceneDO;
import com.storycraft.web.dto.ai.GenerateActorLinesReq;
import com.storycraft.web.dto.ai.GenerateBGMReq;
import com.storycraft.web.dto.ai.GenerateImageReq;
import com.storycraft.web.dto.ai.GenerateVideoReq;
import com.storycraft.web.dto.common.PageResp;
import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.episode.EpisodeSummaryResp;
import com.storycraft.web.dto.scene.CreateSceneContentReq;
import com.storycraft.web.dto.scene.SceneContentResp;
import com.storycraft.web.dto.scene.SceneSummaryResp;
import com.storycraft.web.dto.scene.UpdateSceneReq;
import com.storycraft.web.dto.scene.UpdateSceneContentReq;
import com.storycraft.web.dto.scene.UpdateSceneTitleReq;
import com.storycraft.web.dto.subtitle.CreateSubtitleReq;
import com.storycraft.web.dto.subtitle.SubtitleResp;
import com.storycraft.web.dto.subtitle.UpdateSubtitleReq;

import java.util.List;

public interface EpisodeService {
    /**
     * 获取场景详情
     *
     * @param id 场景ID
     * @return 场景DO
     */
    SceneDO getEpisodeScene(Long id);

    /**
     * 更新场景
     *
     * @param sceneId 场景ID
     * @param req 更新场景请求
     * @return 更新后的场景DO
     */
    SceneDO updateEpisodeScene(Long sceneId, UpdateSceneReq req);

    /**
     * 获取剧本摘要列表
     *
     * @param userId 用户ID
     * @return 剧本摘要列表
     */
    List<EpisodeSummaryResp> getEpisodeSummary(String userId);

    List<String> generateImage(GenerateImageReq req);

    List<String> generateVideo(GenerateVideoReq req);

    List<String> generateBackgroundVoice(GenerateBGMReq req);

    List<String> generateActorLines(GenerateActorLinesReq req);

    /**
     * 创建字幕
     *
     * @param req 创建字幕请求
     * @return {@link SubtitleResp}
     */
    SubtitleResp createSubtitle(CreateSubtitleReq req);

    /**
     * 修改字幕
     *
     * @param req 修改字幕请求
     * @return {@link SubtitleResp}
     */
    SubtitleResp updateSubtitle(UpdateSubtitleReq req);

    /**
     * 获取剧集列表
     *
     * @return 剧集摘要列表
     */
    List<SceneSummaryResp> getEpisodeEpisodes();

    /**
     * 新增场景内容
     */
    SceneContentResp addSceneContent(CreateSceneContentReq req);

    /**
     * 删除场景内容
     */
    void deleteSceneContent(Long contentId);

    /**
     * 查询场景内容
     */
    List<SceneContentResp> getSceneContents(Long sceneId, List<String> type);

    /**
     * 分页查询场景内容
     *
     * @param sceneId 场景ID
     * @param type 内容类型列表
     * @param pageNum 页码（从1开始）
     * @param pageSize 每页大小
     * @return 分页结果
     */
    PageResp<SceneContentResp> getSceneContentsPage(Long sceneId, List<String> type, Integer pageNum, Integer pageSize);

    /**
     * 修改场景内容
     */
    SceneContentResp updateSceneContent(UpdateSceneContentReq req);

    /**
     * 修改场景标题
     *
     * @param req 修改场景标题请求
     * @return 修改后的场景DO
     */
    SceneDO updateSceneTitle(UpdateSceneTitleReq req);

    /**
     * 场景内容重新排序
     *
     * @param req 排序请求（按入参顺序重新修改场景内容顺序）
     */
    void reorderSceneContent(ReorderReq req);

}
