package com.storycraft.service;

import com.storycraft.web.dto.file.PlayAudioResp;

/**
 * 多媒体服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface MultimediaService {

    /**
     * 获取场景内容关联的音频播放地址
     *
     * @param sceneContentId 场景内容ID
     * @return 音频播放地址（为空则表示音频生成中）
     */
    PlayAudioResp getAudioPlayUrl(Long sceneContentId);
}
