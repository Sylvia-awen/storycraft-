package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 配音资源数据对象，对应 `dubbing_resource` 表
 * 用于管理场景中的角色台词配音
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@TableName("dubbing_resource")
public class DubbingResourceDO {

    /**
     * 配音资源ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联场景ID
     */
    @TableField("scene_id")
    private Long sceneId;

    /**
     * 关联字幕/台词ID
     */
    @TableField("subtitle_id")
    private Long subtitleId;

    /**
     * 使用的音色ID（对应 voice_resource 表的 voice_id）
     */
    @TableField("voice_resource_id")
    private String voiceId;

    /**
     * 音频文件ID（关联 attachment 表）
     */
    @TableField("attachment_id")
    private String fileId;

    /**
     * 角色名称
     */
    @TableField("role_name")
    private String roleName;

    /**
     * 台词文本
     */
    @TableField("text_content")
    private String textContent;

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
     * 语速（0.5-2.0）
     */
    @TableField("speed")
    private Double speed;

    /**
     * 音调（-12到12）
     */
    @TableField("pitch")
    private int pitch;

    /**
     * 音量（0-10）
     */
    @TableField("volume")
    private Double volume;

    /**
     * 情绪（happy, sad, angry等）
     */
    @TableField("emotion")
    private String emotion;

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
}
