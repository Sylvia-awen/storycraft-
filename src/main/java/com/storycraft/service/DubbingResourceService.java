package com.storycraft.service;

/**
 * 配音资源服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface DubbingResourceService {

    /**
     * 创建配音资源记录（自动解析音频时长）
     *
     * @param sceneId 场景ID
     * @param subtitleId 字幕ID（可选）
     * @param voiceId 音色ID
     * @param fileId 文件ID
     * @param roleName 角色名称
     * @param textContent 台词文本
     * @param audioBytes 音频字节数组（用于解析时长）
     * @param speed 语速
     * @param pitch 音调
     * @param volume 音量
     * @param emotion 情绪
     * @return 配音资源ID
     */
    Long createDubbingResource(Long sceneId, Long subtitleId, String voiceId,
                              String fileId, String roleName, String textContent,
                              byte[] audioBytes, Double speed, int pitch,
                              Double volume, String emotion);

    /**
     * 创建配音资源记录（自动解析音频时长，支持设置时间轴）
     *
     * @param sceneId 场景ID
     * @param subtitleId 字幕ID（可选）
     * @param voiceId 音色ID
     * @param fileId 文件ID
     * @param roleName 角色名称
     * @param textContent 台词文本
     * @param audioBytes 音频字节数组（用于解析时长）
     * @param speed 语速
     * @param pitch 音调
     * @param volume 音量
     * @param emotion 情绪
     * @param startTime 开始时间（毫秒）
     * @param endTime 结束时间（毫秒）
     * @return 配音资源ID
     */
    Long createDubbingResourceWithTimeline(Long sceneId, Long subtitleId, String voiceId,
                                          String fileId, String roleName, String textContent,
                                          byte[] audioBytes, Double speed, int pitch,
                                          Double volume, String emotion,
                                          Long startTime, Long endTime);
}
