package com.storycraft.service;

import com.storycraft.web.dto.voice.QueryVoiceListReq;
import com.storycraft.web.dto.voice.UpdateVoiceReq;
import com.storycraft.web.dto.voice.VoiceResourceResp;

import java.util.List;

/**
 * 音色资源服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface VoiceResourceService {

    /**
     * 创建或获取音色资源
     * 如果voiceId已存在则返回现有记录，否则创建新记录
     *
     * @param voiceId          TTS服务的音色ID
     * @param voiceName        音色名称
     * @param voiceDescription 音色描述
     * @param voiceSource      音色来源（SYSTEM/CUSTOM/CLONED）
     * @param parentVoiceId    父音色ID（可选，对应父音色的voiceId）
     * @param sampleAudioId    试听音频ID（可选）
     * @param userId           用户ID
     * @param seriesId
     * @return voiceId
     */
    String createOrGetVoiceResource(String voiceId, String voiceName, String voiceDescription,
                                    String voiceSource, Long parentVoiceId, String sampleAudioId, String userId, Long seriesId);

    /**
     * 检查音色ID是否存在
     *
     * @param voiceId TTS服务的音色ID
     * @return 是否存在
     */
    boolean existsByVoiceId(String voiceId);

    /**
     * 更新音色资源
     *
     * @param req 更新请求
     */
    void updateVoiceResource(UpdateVoiceReq req);

    /**
     * 查询音色列表
     *
     * @param req 查询请求
     * @return 音色列表
     */
    List<VoiceResourceResp> queryVoiceList(QueryVoiceListReq req);

    /**
     * 删除音色资源
     *
     * @param voiceId 音色ID
     */
    void deleteVoiceResource(String voiceId);
}
