package com.storycraft.util.video.model;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 视频合成上下文
 * 包含视频合成所需的所有轨道数据
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@Builder
public class VideoCompositionContext {

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 场景ID
     */
    private Long sceneId;

    /**
     * 视频轨道（分镜列表）
     * 按时间轴顺序排列
     */
    @Builder.Default
    private List<VideoSegment> videoSegments = new ArrayList<>();

    /**
     * 音频轨道（BGM + 配音）
     * 可包含多个音频，支持混音
     */
    @Builder.Default
    private List<AudioTrack> audioTracks = new ArrayList<>();

    /**
     * 字幕轨道
     * 按时间轴排序
     */
    @Builder.Default
    private List<SubtitleSegment> subtitleSegments = new ArrayList<>();

    /**
     * 字幕样式配置（字号、单行长度等）
     */
    @Builder.Default
    private SubtitleStyle subtitleStyle = SubtitleStyle.defaultStyle();

    /**
     * 视频总时长（毫秒）
     * 从所有轨道中计算得出
     */
    private Long totalDuration;

    /**
     * 检查上下文是否有效
     */
    public boolean isValid() {
        return userId != null && sceneId != null;
    }

    /**
     * 检查是否有视频轨道
     */
    public boolean hasVideoSegments() {
        return videoSegments != null && !videoSegments.isEmpty();
    }

    /**
     * 检查是否有音频轨道
     */
    public boolean hasAudioTracks() {
        return audioTracks != null && !audioTracks.isEmpty();
    }

    /**
     * 检查是否有字幕轨道
     */
    public boolean hasSubtitleSegments() {
        return subtitleSegments != null && !subtitleSegments.isEmpty();
    }

    /**
     * 获取有效的字幕样式配置
     */
    public SubtitleStyle resolveSubtitleStyle() {
        return subtitleStyle != null ? subtitleStyle : SubtitleStyle.defaultStyle();
    }
}
