package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * BGM资源数据对象，对应 `bgm_resource` 表
 * 用于管理场景的背景音乐
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@TableName("bgm_resource")
public class BgmResourceDO {

    /**
     * BGM资源ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 音频文件ID（关联 attachment 表）
     */
    @TableField("attachment_id")
    private String fileId;

    /**
     * 音频名称
     */
    @TableField("audio_name")
    private String audioName;

    /**
     * 生成提示词
     */
    @TableField("prompt")
    private String prompt;

    /**
     * 音乐风格（如 relaxed, tense, happy）
     */
    @TableField("style")
    private String style;

    /**
     * 情绪（如 calm, exciting）
     */
    @TableField("mood")
    private String mood;

    /**
     * 时长（毫秒）
     */
    @TableField("duration")
    private Long duration;

    /**
     * 时间轴开始时间（毫秒）
     */
    @TableField("start_time")
    private Long startTime;

    /**
     * 时间轴结束时间（毫秒）
     */
    @TableField("end_time")
    private Long endTime;

    /**
     * 是否循环: 0-否, 1-是
     */
    @TableField("loop_enabled")
    private Integer loopEnabled;

    /**
     * 音量（0.0-1.0）
     */
    @TableField("volume")
    private Double volume;

    /**
     * 淡入时长（毫秒）
     */
    @TableField("fade_in")
    private Integer fadeIn;

    /**
     * 淡出时长（毫秒）
     */
    @TableField("fade_out")
    private Integer fadeOut;

    /**
     * 状态: 1-已生成, 2-生成中, 3-失败
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;


    /**
     * 关联剧集ID
     */
    @TableField("series_id")
    private Long seriesId;
}
