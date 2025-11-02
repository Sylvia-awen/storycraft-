package com.storycraft.util.video.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 音轨配置类 - 用于视频音频混合
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioTrack {
    /** 音频文件路径 (必填) */
    private String audioPath;

    /** 开始时间（毫秒） */
    private Long startTime;

    /** 结束时间（毫秒） */
    private Long endTime;

    /** 音量 (0.0 - 1.0),默认 1.0 (100%) */
    @Builder.Default
    private double volume = 1.0;

    /** 淡入时长(秒),默认 0.0 (无淡入) */
    @Builder.Default
    private double fadeIn = 0.0;

    /** 淡出时长(秒),默认 0.0 (无淡出) */
    @Builder.Default
    private double fadeOut = 0.0;

    /** 是否循环播放,默认 false */
    @Builder.Default
    private boolean loop = false;

    /** 音轨类型 (BGM/DIALOGUE/SOUND_EFFECT),默认 SOUND_EFFECT */
    @Builder.Default
    private String trackType = "SOUND_EFFECT";

    /** 实际音频时长（毫秒），用于BGM时长调整 */
    private Long actualDuration;
}
