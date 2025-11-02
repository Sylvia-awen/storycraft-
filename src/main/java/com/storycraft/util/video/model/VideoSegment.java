package com.storycraft.util.video.model;

import lombok.Builder;
import lombok.Data;

/**
 * 视频片段模型
 * 代表时间轴上的一个视频/图片片段
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@Builder
public class VideoSegment {

    /**
     * 片段类型：VIDEO 或 IMAGE
     */
    private SegmentType type;

    /**
     * 文件ID（从 attachment 表）
     */
    private String fileId;

    /**
     * 开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 结束时间（毫秒）
     */
    private Long endTime;

    /**
     * 时长（毫秒）
     */
    public Long getDuration() {
        if (startTime != null && endTime != null) {
            return endTime - startTime;
        }
        return null;
    }

    /**
     * 片段类型枚举
     */
    public enum SegmentType {
        /**
         * 视频片段
         */
        VIDEO,

        /**
         * 图片片段
         */
        IMAGE
    }
}
