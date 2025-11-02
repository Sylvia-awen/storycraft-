package com.storycraft.web.dto.bgm;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * BGM资源响应
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class BgmResourceResp {

    /**
     * BGM资源ID
     */
    private Long id;

    /**
     * 关联用户ID
     */
    private String userId;

    /**
     * 音频文件ID（关联 attachment 表）
     */
    private String attachmentId;

    /**
     * 音频下载URL
     */
    private String audioUrl;

    /**
     * 音频名称
     */
    private String audioName;

    /**
     * 生成提示词
     */
    private String prompt;

    /**
     * 音乐风格（如 relaxed, tense, happy）
     */
    private String style;

    /**
     * 情绪（如 calm, exciting）
     */
    private String mood;

    /**
     * 时长（毫秒）
     */
    private Long duration;

    /**
     * 时长描述(格式化,如: 00:05.500)
     */
    private String durationDesc;

    /**
     * 时间轴开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 时间轴结束时间（毫秒）
     */
    private Long endTime;

    /**
     * 是否循环: 0-否, 1-是
     */
    private Integer loopEnabled;

    /**
     * 音量（0.0-1.0）
     */
    private Double volume;

    /**
     * 淡入时长（毫秒）
     */
    private Integer fadeIn;

    /**
     * 淡出时长（毫秒）
     */
    private Integer fadeOut;

    /**
     * 状态: 1-已生成, 2-生成中, 3-失败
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
