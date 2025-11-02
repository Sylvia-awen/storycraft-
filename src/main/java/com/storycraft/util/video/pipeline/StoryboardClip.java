package com.storycraft.util.video.pipeline;

import lombok.Builder;
import lombok.Data;

/**
 * 分镜输入片段，描述源素材及其在目标时间轴上的位置。
 */
@Data
@Builder
public class StoryboardClip {

    /**
     * 对应附件ID或本地文件标识。
     */
    private String resourceId;

    /**
     * 原始素材类型：视频或图片。
     */
    private MediaType mediaType;

    /**
     * 在目标时间轴上的起始时间（毫秒）。
     */
    private long startTime;

    /**
     * 在目标时间轴上的结束时间（毫秒）。
     */
    private long endTime;

    /**
     * 输入顺序，用于确定重叠处理的优先级（越大优先级越高）。
     */
    private int order;

    public long getDuration() {
        return Math.max(0, endTime - startTime);
    }

    /**
     * 素材类型枚举。
     */
    public enum MediaType {
        VIDEO,
        IMAGE
    }
}
