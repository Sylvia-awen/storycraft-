package com.storycraft.service;

/**
 * 视频合成服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface VideoCompositionService {

    /**
     * 合成场景视频
     * 从场景的所有资源（分镜、台词、配音、BGM）生成完整视频
     *
     * @param sceneId 场景ID
     * @return 生成的视频下载地址
     * @throws Exception 合成异常
     */
    String composeSceneVideo(Long sceneId) throws Exception;

    /**
     * 合成剧集视频
     * 将剧集下所有场景的视频拼接成一个完整的剧集视频
     *
     * @param episodeId 剧集ID
     * @return 生成的视频下载地址
     * @throws Exception 合成异常
     */
    String composeEpisodeVideo(Long episodeId) throws Exception;
}
