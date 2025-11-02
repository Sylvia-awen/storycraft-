package com.storycraft.util.video.model;

import lombok.Builder;
import lombok.Data;

/**
 * 字幕片段模型
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@Builder
public class SubtitleSegment {

    /**
     * 开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 结束时间（毫秒）
     */
    private Long endTime;

    /**
     * 字幕文本内容
     */
    private String content;

    /**
     * 脚本类型：1-场景语言，2-对话
     */
    private Integer scriptType;
}
