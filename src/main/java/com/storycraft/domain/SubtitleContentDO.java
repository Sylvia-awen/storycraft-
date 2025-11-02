package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字幕内容数据对象，对应 `subtitle_content` 表。
 * 记录场景下的字幕文本与时间轴。
 */
@Data
@TableName("subtitle_content")
public class SubtitleContentDO {
    /**
     * 字幕ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    /**
     * 关联场景ID
     */
    @TableField("scene_id")
    private Long sceneId;
    /**
     * 起始时间(时间轴,毫秒)
     */
    @TableField("start_time")
    private Long startTime;
    /**
     * 结束时间(时间轴,毫秒)
     */
    @TableField("end_time")
    private Long endTime;
    /**
     * 字幕文本内容
     */
    @TableField("content")
    private String content;
    /**
     * 内容类型: 1-场景语言 2-对话 3-背景音乐
     */
    @TableField("script_type")
    private Integer scriptType;
    /**
     * 附件ID (BGM类型台词存储BGM文件地址)
     */
    @TableField("file_id")
    private String fileId;
    /**
     * 关联配音资源ID
     */
    @TableField("dubbing_resource_id")
    private Long dubbingResourceId;
    /**
     * 关联音色ID（对应 voice_resource 表的 voice_id）
     */
    @TableField("voice_resource_id")
    private String voiceId;
    /**
     * 排序字段（数字越小越靠前）
     */
    @TableField("order_num")
    private Integer orderNum;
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
