package com.storycraft.util.video.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频信息配置类
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoInfo {
    /** 视频宽度,默认 1920 (1080p) */
    @Builder.Default
    private int width = 1920;

    /** 视频高度,默认 1080 (1080p) */
    @Builder.Default
    private int height = 1080;

    /** 帧率 (fps),默认 30 */
    @Builder.Default
    private double fps = 30.0;
}
