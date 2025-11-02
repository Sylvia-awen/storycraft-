package com.storycraft.web.dto.voice;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 音色资源响应
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class VoiceResourceResp {

    /**
     * TTS服务的音色ID（如 MiniMax 返回的音色ID）
     */
    private String voiceId;

    /**
     * 音色名称（如：楚青、男一）
     */
    private String voiceName;

    /**
     * 父音色ID（如果是从父音色克隆/生成的，对应父音色的voiceId）
     */
    private Long parentVoiceId;

    /**
     * 音色描述
     */
    private String voiceDescription;

    /**
     * 音色来源: SYSTEM-系统预设, CUSTOM-自定义, CLONED-克隆
     */
    private String voiceSource;

    /**
     * 试听音频ID（关联 attachment 表）
     */
    private String sampleAudioId;

    /**
     * 试听音频下载URL
     */
    private String sampleAudioUrl;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 状态: 1-设置, 2-未设置
     */
    private Integer status;

    /**
     * 状态描述
     */
    private String statusDesc;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
