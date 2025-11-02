package com.storycraft.util.video.pipeline;

import lombok.Builder;
import lombok.Data;

/**
 * 经过处理后的时间轴片段，包含原始分镜与自动插入的空白片段。
 */
@Data
@Builder
public class TimelineSegment {

    /**
     * 片段类别：原始素材或空白填充。
     */
    private SegmentCategory category;

    /**
     * 对应的原始分镜，空白片段时为空。
     */
    private StoryboardClip sourceClip;

    /**
     * 时间轴起始时间（毫秒）。
     */
    private long startTime;

    /**
     * 时间轴结束时间（毫秒）。
     */
    private long endTime;

    public long getDuration() {
        return Math.max(0, endTime - startTime);
    }

    public enum SegmentCategory {
        ORIGINAL,
        BLANK
    }
}
