package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 音色资源数据对象，对应 `voice_resource` 表
 * 用于管理TTS音色配置（系统预设/自定义音色）
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@TableName("voice_resource")
public class VoiceResourceDO {

    /**
     * 音色资源ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * TTS服务的音色ID（如 MiniMax 返回的音色ID）
     */
    @TableField("voice_id")
    private String voiceId;

    /**
     * 音色名称（如：楚青、男一）
     */
    @TableField("voice_name")
    private String voiceName;

    /**
     * 父音色ID（如果是从父音色克隆/生成的，对应父音色的 voice_id）
     */
    @TableField("parent_voice_id")
    private Long parentVoiceId;

    /**
     * 音色描述
     */
    @TableField("voice_description")
    private String voiceDescription;

    /**
     * 音色来源: SYSTEM-系统预设, CUSTOM-自定义, CLONED-克隆
     */
    @TableField("voice_source")
    private String voiceSource;

    /**
     * 试听音频ID（关联 attachment 表）
     */
    @TableField("sample_audio_id")
    private String sampleAudioId;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 状态: 1-设置, 2-未设置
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
     * 系列ID
     */
    @TableField("series_id")
    private Long seriesId;
}
